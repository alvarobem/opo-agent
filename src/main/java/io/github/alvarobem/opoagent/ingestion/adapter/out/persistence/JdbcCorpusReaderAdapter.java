package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence;

import io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity.BlockEntity;
import io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity.BlockVersionEntity;
import io.github.alvarobem.opoagent.ingestion.application.port.out.CorpusReaderPort;
import io.github.alvarobem.opoagent.ingestion.domain.NormBlock;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Reads the whole corpus in one query; the rows come ordered, so blocks are grouped as they stream by. */
@Component
@RequiredArgsConstructor
class JdbcCorpusReaderAdapter implements CorpusReaderPort {

    private final JdbcClient jdbc;

    @Override
    public List<NormBlock> findAllBlocks() {
        var blocks = new LinkedHashMap<Long, Group>();
        jdbc.sql("""
                        SELECT n.boe_id, n.title AS norm_title, b.id AS block_id, b.boe_block_id, b.type,
                               b.title AS block_title, v.text, v.publication_date, v.in_force_from,
                               v.in_force_until, v.amending_norm_id, v.content_hash
                        FROM block b
                        JOIN norm n ON n.id = b.norm_id
                        JOIN block_version v ON v.block_id = b.id
                        ORDER BY n.id, b.id, v.publication_date, v.id
                        """)
                .query((rs, i) -> {
                    var group = blocks.computeIfAbsent(rs.getLong("block_id"), id -> {
                        try {
                            return new Group(rs.getString("boe_id"), rs.getString("norm_title"),
                                    new BlockEntity(rs.getString("boe_block_id"), rs.getString("type"),
                                            rs.getString("block_title")));
                        } catch (java.sql.SQLException e) {
                            throw new IllegalStateException(e);
                        }
                    });
                    group.versions().add(new BlockVersionEntity(rs.getString("text"),
                            rs.getObject("publication_date", LocalDate.class),
                            rs.getObject("in_force_from", LocalDate.class),
                            rs.getObject("in_force_until", LocalDate.class),
                            rs.getString("amending_norm_id"), rs.getString("content_hash")));
                    return null;
                })
                .list();
        return blocks.values().stream()
                .map(group -> new NormBlock(group.normId(), group.normTitle(), group.block().toDomain(group.versions())))
                .toList();
    }

    private record Group(String normId, String normTitle, BlockEntity block, List<BlockVersionEntity> versions) {
        Group(String normId, String normTitle, BlockEntity block) {
            this(normId, normTitle, block, new ArrayList<>());
        }
    }
}
