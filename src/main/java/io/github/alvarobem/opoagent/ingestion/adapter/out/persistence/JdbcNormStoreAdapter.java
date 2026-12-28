package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence;

import io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity.BlockEntity;
import io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity.BlockVersionEntity;
import io.github.alvarobem.opoagent.ingestion.application.port.out.NormStorePort;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Optional;

/** PostgreSQL corpus. Upserts keyed by what the BOE publishes make every write idempotent. */
@Component
@RequiredArgsConstructor
class JdbcNormStoreAdapter implements NormStorePort {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    @Override
    public void saveNorm(NormMetadata norm) {
        jdbc.sql("""
                        INSERT INTO norm (boe_id, title, rank, updated_at) VALUES (:boeId, :title, :rank, :updatedAt)
                        ON CONFLICT (boe_id) DO UPDATE
                        SET title = EXCLUDED.title, rank = EXCLUDED.rank, updated_at = EXCLUDED.updated_at
                        """)
                .param("boeId", norm.id())
                .param("title", norm.title())
                .param("rank", norm.rank())
                .param("updatedAt", Timestamp.from(norm.updatedAt()))
                .update();
    }

    @Override
    public Optional<Block> findBlock(String normId, String blockId) {
        var row = jdbc.sql("""
                        SELECT b.id, b.boe_block_id, b.type, b.title FROM block b
                        JOIN norm n ON n.id = b.norm_id
                        WHERE n.boe_id = :normId AND b.boe_block_id = :blockId
                        """)
                .param("normId", normId)
                .param("blockId", blockId)
                .query((rs, i) -> new Object[]{rs.getLong("id"),
                        new BlockEntity(rs.getString("boe_block_id"), rs.getString("type"), rs.getString("title"))})
                .optional();
        return row.map(found -> ((BlockEntity) found[1]).toDomain(versionsOf((Long) found[0])));
    }

    @Override
    public Optional<LocalDate> sourceUpdatedOn(String normId, String blockId) {
        return jdbc.sql("""
                        SELECT b.source_updated_on FROM block b JOIN norm n ON n.id = b.norm_id
                        WHERE n.boe_id = :normId AND b.boe_block_id = :blockId AND b.source_updated_on IS NOT NULL
                        """)
                .param("normId", normId)
                .param("blockId", blockId)
                .query((rs, i) -> rs.getObject("source_updated_on", LocalDate.class))
                .optional();
    }

    @Override
    public void saveBlock(String normId, Block block, LocalDate sourceUpdatedOn) {
        var entity = BlockEntity.from(block);
        transaction.executeWithoutResult(status -> {
            long blockId = jdbc.sql("""
                            INSERT INTO block (norm_id, boe_block_id, type, title, source_updated_on)
                            VALUES ((SELECT id FROM norm WHERE boe_id = :normId), :boeBlockId, :type, :title,
                                    :sourceUpdatedOn)
                            ON CONFLICT (norm_id, boe_block_id) DO UPDATE
                            SET type = EXCLUDED.type, title = EXCLUDED.title,
                                source_updated_on = EXCLUDED.source_updated_on
                            RETURNING id
                            """)
                    .param("normId", normId)
                    .param("boeBlockId", entity.boeBlockId())
                    .param("type", entity.type())
                    .param("title", entity.title())
                    .param("sourceUpdatedOn", sourceUpdatedOn)
                    .query(Long.class)
                    .single();
            block.versions().stream().map(BlockVersionEntity::from).forEach(version -> saveVersion(blockId, version));
        });
    }

    private void saveVersion(long blockId, BlockVersionEntity version) {
        jdbc.sql("""
                        INSERT INTO block_version (block_id, text, publication_date, in_force_from, in_force_until,
                                                   amending_norm_id, content_hash)
                        VALUES (:blockId, :text, :publicationDate, :inForceFrom, :inForceUntil, :amendingNormId,
                                :contentHash)
                        ON CONFLICT (block_id, publication_date, content_hash) DO UPDATE
                        SET in_force_from = EXCLUDED.in_force_from, in_force_until = EXCLUDED.in_force_until,
                            amending_norm_id = EXCLUDED.amending_norm_id
                        """)
                .param("blockId", blockId)
                .param("text", version.text())
                .param("publicationDate", version.publicationDate())
                .param("inForceFrom", version.inForceFrom())
                .param("inForceUntil", version.inForceUntil())
                .param("amendingNormId", version.amendingNormId())
                .param("contentHash", version.contentHash())
                .update();
    }

    private java.util.List<BlockVersionEntity> versionsOf(long blockId) {
        return jdbc.sql("""
                        SELECT text, publication_date, in_force_from, in_force_until, amending_norm_id, content_hash
                        FROM block_version WHERE block_id = :blockId ORDER BY publication_date, id
                        """)
                .param("blockId", blockId)
                .query((rs, i) -> new BlockVersionEntity(rs.getString("text"),
                        rs.getObject("publication_date", java.time.LocalDate.class),
                        rs.getObject("in_force_from", java.time.LocalDate.class),
                        rs.getObject("in_force_until", java.time.LocalDate.class),
                        rs.getString("amending_norm_id"), rs.getString("content_hash")))
                .list();
    }
}
