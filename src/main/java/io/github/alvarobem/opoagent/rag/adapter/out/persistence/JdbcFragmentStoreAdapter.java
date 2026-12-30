package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FragmentStorePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Component
@RequiredArgsConstructor
class JdbcFragmentStoreAdapter implements FragmentStorePort {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    @Override
    public void replaceFragments(ArticleVersion version, List<Fragment> fragments) {
        CorpusAccess.unavailableOnFailure(() -> transaction.executeWithoutResult(status -> {
            jdbc.sql("""
                            DELETE FROM fragment
                            WHERE norm_boe_id = :normId AND block_id = :blockId
                              AND publication_date = :publicationDate AND content_hash = :contentHash
                            """)
                    .param("normId", version.normId())
                    .param("blockId", version.blockId())
                    .param("publicationDate", version.publicationDate())
                    .param("contentHash", version.contentHash())
                    .update();
            fragments.forEach(fragment -> insert(version, fragment));
        }));
    }

    private void insert(ArticleVersion version, Fragment fragment) {
        jdbc.sql("""
                        INSERT INTO fragment (norm_boe_id, block_id, publication_date, content_hash, position,
                                              reference, text, in_force_from, in_force_until, norm_name, article,
                                              amending_norm_id)
                        VALUES (:normId, :blockId, :publicationDate, :contentHash, :position,
                                :reference, :text, :inForceFrom, :inForceUntil, :normName, :article,
                                :amendingNormId)
                        """)
                .param("normId", version.normId())
                .param("blockId", version.blockId())
                .param("publicationDate", version.publicationDate())
                .param("contentHash", version.contentHash())
                .param("position", fragment.position())
                .param("reference", fragment.reference())
                .param("text", fragment.text())
                .param("inForceFrom", version.inForceFrom().orElse(null))
                .param("inForceUntil", version.inForceUntil().orElse(null))
                .param("normName", version.normName())
                .param("article", version.article())
                .param("amendingNormId", version.amendingNormId())
                .update();
    }
}
