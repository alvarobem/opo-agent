package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FragmentEmbeddingStorePort;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.rag.domain.FragmentToEmbed;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

/** Reads fragments whose {@code embedding} is null and fills it. */
@Component
@RequiredArgsConstructor
class JdbcFragmentEmbeddingStoreAdapter implements FragmentEmbeddingStorePort {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    @Override
    public List<FragmentToEmbed> findWithoutEmbedding(int limit) {
        return CorpusAccess.unavailableOnFailure(() ->
                jdbc.sql("SELECT id, text FROM fragment WHERE embedding IS NULL ORDER BY id LIMIT :limit")
                        .param("limit", limit)
                        .query((rs, i) -> new FragmentToEmbed(rs.getLong("id"), rs.getString("text")))
                        .list());
    }

    @Override
    public void saveEmbeddings(Map<Long, Embedding> embeddingByFragmentId) {
        CorpusAccess.unavailableOnFailure(() -> transaction.executeWithoutResult(status ->
                embeddingByFragmentId.forEach((id, embedding) ->
                        jdbc.sql("UPDATE fragment SET embedding = CAST(:embedding AS vector) WHERE id = :id")
                                .param("embedding", PgVector.literal(embedding))
                                .param("id", id)
                                .update())));
    }
}
