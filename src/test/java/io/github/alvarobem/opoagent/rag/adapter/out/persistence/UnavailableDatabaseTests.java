package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.in.CorpusUnavailableException;
import io.github.alvarobem.opoagent.rag.domain.ArticleId;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A database that does not answer must reach the callers as {@link CorpusUnavailableException}, with the original
 * failure as cause. No database or Docker needed: the data source refuses every connection.
 */
class UnavailableDatabaseTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    private final DataSource dataSource = refusingDataSource();
    private final JdbcClient jdbc = JdbcClient.create(new JdbcTemplate(dataSource));
    private final TransactionTemplate transaction = new TransactionTemplate(
            new DataSourceTransactionManager(dataSource));

    @Test
    void articleLookupTranslatesTheFailure() {
        var adapter = new JdbcArticleLookupAdapter(jdbc);

        assertUnavailable(() -> adapter.find(new ArticleId("Ley 39/2015", "122"), TODAY));
    }

    @Test
    void fullTextSearchTranslatesTheFailure() {
        var adapter = new JdbcFullTextSearchAdapter(jdbc);

        assertUnavailable(() -> adapter.search("plazos", 5, TODAY));
    }

    @Test
    void vectorSearchTranslatesTheFailure() {
        var adapter = new JdbcVectorFragmentSearchAdapter(jdbc, new FixedEmbedder());

        assertUnavailable(() -> adapter.search("plazos", 5, TODAY));
    }

    @Test
    void embeddingStoreTranslatesTheFailureOfReadingAndOfSaving() {
        var adapter = new JdbcFragmentEmbeddingStoreAdapter(jdbc, transaction);

        assertUnavailable(() -> adapter.findWithoutEmbedding(10));
        assertUnavailable(() -> adapter.saveEmbeddings(Map.of(1L, new Embedding(new float[]{1f}))));
    }

    @Test
    void fragmentStoreTranslatesTheFailure() {
        var adapter = new JdbcFragmentStoreAdapter(jdbc, transaction);
        var version = new ArticleVersion("BOE-A-2015-10565", "Ley 39/2015", "a1", "Artículo 1", TODAY,
                "BOE-A-2015-10565", "hash", Optional.empty(), Optional.empty(), "texto");

        assertUnavailable(() -> adapter.replaceFragments(version, List.of()));
    }

    private static void assertUnavailable(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOf(CorpusUnavailableException.class)
                .hasMessage("The corpus did not answer.")
                .hasCauseInstanceOf(Exception.class);
    }

    private static DataSource refusingDataSource() {
        try {
            var dataSource = mock(DataSource.class);
            when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));
            return dataSource;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final class FixedEmbedder implements io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort {

        @Override
        public List<Embedding> embedFragments(List<String> texts) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Embedding embedQuestion(String question) {
            return new Embedding(new float[]{1f, 0f});
        }
    }
}
