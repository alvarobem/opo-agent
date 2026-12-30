package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.ArticleLookupPort;
import io.github.alvarobem.opoagent.rag.domain.ArticleId;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Exact lookup over {@code fragment}: no tsvector, no ranking. The norm and the article are compared whole, never
 * with {@code LIKE}, so a {@code %} typed by the user is only text.
 *
 * <p>The fragments are what the chat has to read, and they already carry the short norm name and the article
 * (V5), so the rag module does not read ingestion's {@code block} tables. The subquery chooses the version: among
 * those in force it takes the one that started last, and the outer query returns all of that version's fragments.
 */
@Component
@RequiredArgsConstructor
class JdbcArticleLookupAdapter implements ArticleLookupPort {

    private final JdbcClient jdbc;

    @Override
    public List<RetrievedFragment> find(ArticleId id, LocalDate onDate) {
        return CorpusAccess.unavailableOnFailure(() -> jdbc.sql("""
                        SELECT f.norm_name, f.article, f.in_force_from, f.amending_norm_id, f.text, f.position
                        FROM fragment f
                        WHERE (f.norm_boe_id, f.block_id, f.publication_date, f.content_hash) = (
                            SELECT v.norm_boe_id, v.block_id, v.publication_date, v.content_hash
                            FROM fragment v
                            WHERE lower(v.norm_name) = lower(:norm)
                              AND lower(v.article) = lower(:article)
                              AND v.in_force_from IS NOT NULL
                              AND v.in_force_from <= :onDate
                              AND (v.in_force_until IS NULL OR v.in_force_until > :onDate)
                            ORDER BY v.in_force_from DESC, v.publication_date DESC, v.norm_boe_id, v.block_id,
                                     v.content_hash
                            LIMIT 1)
                        ORDER BY f.position
                        """)
                .param("norm", id.norm())
                .param("article", id.article())
                .param("onDate", onDate)
                .query((rs, i) -> new RetrievedFragment(rs.getString("norm_name"), rs.getString("article"),
                        rs.getObject("in_force_from", LocalDate.class), rs.getString("amending_norm_id"),
                        rs.getString("text"), rs.getInt("position"), 0))
                .list());
    }
}
