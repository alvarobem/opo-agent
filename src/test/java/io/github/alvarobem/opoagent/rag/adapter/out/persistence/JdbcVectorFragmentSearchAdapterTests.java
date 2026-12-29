package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentEmbeddingStorePort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentSearchPort;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vector search against real pgvector. The model is replaced by a fake that always puts a question at (1, 0, ...),
 * so what is tested is the SQL: the order by cosine distance, the in-force filter and the embedded-only rule.
 */
@SpringBootTest(properties = "opo.rag.search=vector")
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, JdbcVectorFragmentSearchAdapterTests.FakeModel.class})
class JdbcVectorFragmentSearchAdapterTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);
    private static final LocalDate D2020 = LocalDate.of(2020, 1, 1);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    static final List<String> QUESTIONS = new ArrayList<>();

    @Autowired
    FragmentSearchPort search;

    @Autowired
    FragmentEmbeddingStorePort embeddings;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.execute("truncate table fragment restart identity");
        QUESTIONS.clear();
    }

    @Test
    void theNearestFragmentsComeFirstWithSimilarityAsRank() {
        add("same direction", D2015, null, 1f, 0f);
        add("halfway", D2015, null, 1f, 1f);
        add("orthogonal", D2015, null, 0f, 1f);

        var hits = search.search("anything", 5, TODAY);

        assertThat(hits).extracting(h -> h.text()).containsExactly("same direction", "halfway", "orthogonal");
        assertThat(hits.get(0).rank()).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-6));
        assertThat(hits.get(1).rank()).isCloseTo(Math.sqrt(0.5), org.assertj.core.data.Offset.offset(1e-6));
        assertThat(hits.get(2).rank()).isCloseTo(0.0, org.assertj.core.data.Offset.offset(1e-6));
    }

    @Test
    void returnsAtMostTopKEvenWhenNothingIsRelated() {
        add("one", D2015, null, 0f, 1f);
        add("two", D2015, null, 0f, 1f);
        add("three", D2015, null, 0f, 1f);

        assertThat(search.search("anything", 2, TODAY)).hasSize(2);
    }

    @Test
    void aFragmentWithoutEmbeddingIsNeverFound() {
        add("embedded", D2015, null, 1f, 0f);
        insert("not embedded yet", D2015, null);

        assertThat(search.search("anything", 5, TODAY)).extracting(h -> h.text()).containsExactly("embedded");
    }

    @Test
    void onlyTheVersionInForceOnTheDateIsFound() {
        add("old", D2015, D2020, 1f, 0f);
        add("new", D2020, null, 1f, 0f);
        add("future", TODAY.plusDays(1), null, 1f, 0f);

        assertThat(search.search("anything", 5, TODAY)).extracting(h -> h.text()).containsExactly("new");
        assertThat(search.search("anything", 5, D2020.minusDays(1))).extracting(h -> h.text())
                .containsExactly("old");
    }

    @Test
    void aVersionWithAnUnknownStartIsNeverInForce() {
        add("unknown start", null, null, 1f, 0f);

        assertThat(search.search("anything", 5, TODAY)).isEmpty();
    }

    @Test
    void theQuestionIsEmbeddedAsAQuestion() {
        search.search("¿Cuál es el plazo?", 5, TODAY);

        assertThat(QUESTIONS).containsExactly("¿Cuál es el plazo?");
    }

    private void add(String text, LocalDate from, LocalDate until, float x, float y) {
        insert(text, from, until);
        var id = jdbc.queryForObject("SELECT id FROM fragment WHERE text = ?", Long.class, text);
        var values = new float[384];
        values[0] = x;
        values[1] = y;
        embeddings.saveEmbeddings(Map.of(id, new Embedding(values)));
    }

    private void insert(String text, LocalDate from, LocalDate until) {
        jdbc.update("""
                INSERT INTO fragment (norm_boe_id, block_id, publication_date, content_hash, position, reference, text,
                                      in_force_from, in_force_until, norm_name, article, amending_norm_id)
                VALUES ('n', ?, DATE '2015-10-02', 'h', 0, 'Ley 39/2015, art. 1', ?, ?, ?, 'Ley 39/2015', '1', 'n')
                """, text, text, from, until);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeModel {

        @Bean
        @Primary
        EmbeddingPort fakeEmbeddingPort() {
            return new EmbeddingPort() {
                @Override
                public List<Embedding> embedFragments(List<String> texts) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Embedding embedQuestion(String question) {
                    QUESTIONS.add(question);
                    var values = new float[384];
                    values[0] = 1f;
                    return new Embedding(values);
                }
            };
        }
    }
}
