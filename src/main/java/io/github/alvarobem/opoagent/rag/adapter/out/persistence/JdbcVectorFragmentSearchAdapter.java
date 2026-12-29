package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentSearchPort;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Vector search over {@code fragment.embedding}, used when {@code opo.rag.search=vector}.
 *
 * <ol>
 *   <li>The question is embedded as a question (see {@link EmbeddingPort}).</li>
 *   <li>{@code <=>} is the cosine distance, the metric the index and the model are built for; the nearest fragments
 *       come first. {@code 1 - distance} is returned as the rank, so a higher rank is still better.</li>
 *   <li>Only embedded fragments take part, and the version must be in force on the date, as in full-text search.</li>
 * </ol>
 * Unlike full text, this always finds the {@code topK} nearest fragments, however unrelated: there is no "nothing
 * matches". Deciding that nothing supports the answer is not this adapter's job yet.
 */
@Component
@ConditionalOnProperty(name = "opo.rag.search", havingValue = "vector")
@RequiredArgsConstructor
class JdbcVectorFragmentSearchAdapter implements FragmentSearchPort {

    private final JdbcClient jdbc;
    private final EmbeddingPort embedder;

    @Override
    public List<RetrievedFragment> search(String text, int topK, LocalDate onDate) {
        var question = PgVector.literal(embedder.embedQuestion(text));
        return jdbc.sql("""
                        SELECT f.norm_name, f.article, f.in_force_from, f.amending_norm_id, f.text, f.position,
                               1 - (f.embedding <=> CAST(:question AS vector)) AS rank
                        FROM fragment f
                        WHERE f.embedding IS NOT NULL
                          AND f.in_force_from IS NOT NULL
                          AND f.in_force_from <= :onDate
                          AND (f.in_force_until IS NULL OR f.in_force_until > :onDate)
                        ORDER BY f.embedding <=> CAST(:question AS vector), f.norm_boe_id, f.block_id, f.position
                        LIMIT :topK
                        """)
                .param("question", question)
                .param("onDate", onDate)
                .param("topK", topK)
                .query((rs, i) -> new RetrievedFragment(rs.getString("norm_name"), rs.getString("article"),
                        rs.getObject("in_force_from", LocalDate.class), rs.getString("amending_norm_id"),
                        rs.getString("text"), rs.getInt("position"), rs.getDouble("rank")))
                .list();
    }
}
