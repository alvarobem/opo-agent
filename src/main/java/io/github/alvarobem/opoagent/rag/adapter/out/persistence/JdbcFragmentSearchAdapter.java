package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FragmentSearchPort;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * PostgreSQL full-text search over {@code fragment.search_vector}.
 *
 * <ol>
 *   <li>{@code plainto_tsquery('spanish', text)} turns the question into stemmed words, dropping stop words and
 *       any query syntax typed in the text. It joins them with AND, and a question holds words such as "cuál" or
 *       "cómo" that no article contains, so AND would match nothing. The operators are replaced by OR: only the
 *       operators change, on a query Postgres has already sanitised.</li>
 *   <li>{@code search_vector @@ query} keeps the fragments that contain any of the words (the GIN index answers
 *       this).</li>
 *   <li>The version must be in force on the date: started on or before it and not ended by it. An unknown start is
 *       never in force.</li>
 *   <li>{@code ts_rank} orders the matches: with OR, a fragment holding more distinct words of the question ranks
 *       higher. Ties break on a stable key so the same search always answers the same.</li>
 * </ol>
 */
@Component
@ConditionalOnProperty(name = "opo.rag.search", havingValue = "fulltext", matchIfMissing = true)
@RequiredArgsConstructor
class JdbcFragmentSearchAdapter implements FragmentSearchPort {

    private final JdbcClient jdbc;

    @Override
    public List<RetrievedFragment> search(String text, int topK, LocalDate onDate) {
        return jdbc.sql("""
                        SELECT f.norm_name, f.article, f.in_force_from, f.amending_norm_id, f.text, f.position,
                               ts_rank(f.search_vector, q.query) AS rank
                        FROM fragment f,
                             (SELECT replace(plainto_tsquery('spanish', :text)::text, '&', '|')::tsquery) AS q(query)
                        WHERE f.search_vector @@ q.query
                          AND f.in_force_from IS NOT NULL
                          AND f.in_force_from <= :onDate
                          AND (f.in_force_until IS NULL OR f.in_force_until > :onDate)
                        ORDER BY rank DESC, f.norm_boe_id, f.block_id, f.position
                        LIMIT :topK
                        """)
                .param("text", text)
                .param("onDate", onDate)
                .param("topK", topK)
                .query((rs, i) -> new RetrievedFragment(rs.getString("norm_name"), rs.getString("article"),
                        rs.getObject("in_force_from", LocalDate.class), rs.getString("amending_norm_id"),
                        rs.getString("text"), rs.getInt("position"), rs.getDouble("rank")))
                .list();
    }
}
