package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FragmentEmbeddingStorePort;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class JdbcFragmentEmbeddingStoreAdapterTests {

    @Autowired
    FragmentEmbeddingStorePort store;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.execute("truncate table fragment restart identity");
        for (int position = 0; position < 3; position++) {
            jdbc.update("""
                    INSERT INTO fragment (norm_boe_id, block_id, publication_date, content_hash, position, reference,
                                          text, norm_name, article, amending_norm_id)
                    VALUES ('n', 'b', DATE '2015-10-02', 'h', ?, 'Ley 39/2015, art. 1', ?, 'Ley 39/2015', '1', 'n')
                    """, position, "text " + position);
        }
    }

    @Test
    void listsFragmentsWithoutEmbeddingInStableOrderUpToTheLimit() {
        var pending = store.findWithoutEmbedding(2);

        assertThat(pending).extracting(f -> f.text()).containsExactly("text 0", "text 1");
    }

    @Test
    void aSavedEmbeddingIsNotListedAgainAndTheOthersAre() {
        var first = store.findWithoutEmbedding(1).getFirst();

        store.saveEmbeddings(Map.of(first.id(), embedding(0.25f)));

        assertThat(store.findWithoutEmbedding(10)).extracting(f -> f.text()).containsExactly("text 1", "text 2");
    }

    @Test
    void theVectorIsStoredWithItsValues() {
        var first = store.findWithoutEmbedding(1).getFirst();

        store.saveEmbeddings(Map.of(first.id(), embedding(0.25f)));

        var stored = jdbc.queryForObject("SELECT vector_dims(embedding) FROM fragment WHERE id = ?", Integer.class,
                first.id());
        var firstValue = jdbc.queryForObject("SELECT (embedding::real[])[1] FROM fragment WHERE id = ?",
                Float.class, first.id());
        assertThat(stored).isEqualTo(384);
        assertThat(firstValue).isEqualTo(0.25f);
    }

    @Test
    void anEmbeddingOfAnotherSizeIsRejectedAndNothingIsSaved() {
        var pending = store.findWithoutEmbedding(2);

        assertThatThrownBy(() -> store.saveEmbeddings(Map.of(
                pending.get(0).id(), embedding(0.1f),
                pending.get(1).id(), new Embedding(new float[]{1f, 2f}))))
                .isInstanceOf(RuntimeException.class);

        assertThat(store.findWithoutEmbedding(10)).hasSize(3);
    }

    static Embedding embedding(float value) {
        var values = new float[384];
        java.util.Arrays.fill(values, value);
        return new Embedding(values);
    }
}
