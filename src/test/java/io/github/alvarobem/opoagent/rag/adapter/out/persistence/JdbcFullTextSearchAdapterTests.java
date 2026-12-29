package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FullTextSearchPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentStorePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class JdbcFullTextSearchAdapterTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);
    private static final LocalDate D2020 = LocalDate.of(2020, 1, 1);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    @Autowired
    FragmentStorePort store;

    @Autowired
    FullTextSearchPort search;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.execute("truncate table fragment restart identity");
    }

    @Test
    void findsTheFragmentsThatContainTheWordsOfTheQuestionWithTheirCitationFields() {
        index("a30", "Artículo 30", "h1", Optional.of(D2015), Optional.empty(),
                "Los plazos señalados por días se cuentan desde el día siguiente.");
        index("a21", "Artículo 21", "h2", Optional.of(D2015), Optional.empty(),
                "La Administración está obligada a dictar resolución expresa.");

        var hits = search.search("plazos señalados por días", 5, TODAY);

        assertThat(hits).hasSize(1);
        var hit = hits.getFirst();
        assertThat(hit.norm()).isEqualTo("Ley 39/2015");
        assertThat(hit.article()).isEqualTo("30");
        assertThat(hit.versionDate()).isEqualTo(D2015);
        assertThat(hit.boeId()).isEqualTo("BOE-A-2015-10565");
        assertThat(hit.text()).startsWith("Los plazos señalados");
        assertThat(hit.rank()).isPositive();
    }

    @Test
    void matchesInflectedWordsNotOnlyExactOnes() {
        index("a30", "Artículo 30", "h1", Optional.of(D2015), Optional.empty(), "El plazo se cuenta en días.");

        assertThat(search.search("plazos", 5, TODAY)).hasSize(1);
    }

    @Test
    void aVersionAlreadyReplacedIsNotFoundButTheCurrentOneIs() {
        index("a30", "Artículo 30", "old", Optional.of(D2015), Optional.of(D2020), "plazo antiguo de diez días");
        index("a30", "Artículo 30", "new", Optional.of(D2020), Optional.empty(), "plazo nuevo de veinte días");

        var hits = search.search("plazo", 5, TODAY);

        assertThat(hits).extracting(h -> h.text()).containsExactly("plazo nuevo de veinte días");
    }

    @Test
    void theEndDateIsExclusiveAndTheStartDateInclusive() {
        index("a30", "Artículo 30", "old", Optional.of(D2015), Optional.of(D2020), "plazo antiguo");
        index("a30", "Artículo 30", "new", Optional.of(D2020), Optional.empty(), "plazo nuevo");

        assertThat(search.search("plazo", 5, D2020.minusDays(1))).extracting(h -> h.text())
                .containsExactly("plazo antiguo");
        assertThat(search.search("plazo", 5, D2020)).extracting(h -> h.text()).containsExactly("plazo nuevo");
    }

    @Test
    void aVersionNotYetInForceIsNotFound() {
        index("a30", "Artículo 30", "future", Optional.of(TODAY.plusDays(1)), Optional.empty(), "plazo futuro");

        assertThat(search.search("plazo", 5, TODAY)).isEmpty();
    }

    @Test
    void aVersionWithAnUnknownStartIsNeverInForce() {
        index("a30", "Artículo 30", "unknown", Optional.empty(), Optional.empty(), "plazo sin fecha de inicio");

        assertThat(search.search("plazo", 5, TODAY)).isEmpty();
    }

    @Test
    void returnsAtMostTopKBestFirst() {
        index("a1", "Artículo 1", "h1", Optional.of(D2015), Optional.empty(), "plazo");
        index("a2", "Artículo 2", "h2", Optional.of(D2015), Optional.empty(), "plazo plazo plazo plazo");
        index("a3", "Artículo 3", "h3", Optional.of(D2015), Optional.empty(), "plazo plazo");

        var hits = search.search("plazo", 2, TODAY);

        assertThat(hits).extracting(h -> h.article()).containsExactly("2", "3");
        assertThat(hits.getFirst().rank()).isGreaterThan(hits.getLast().rank());
    }

    @Test
    void aQuestionMadeOnlyOfStopWordsFindsNothingInsteadOfFailing() {
        index("a30", "Artículo 30", "h1", Optional.of(D2015), Optional.empty(), "el plazo de la ley");

        assertThat(search.search("de la el", 5, TODAY)).isEmpty();
    }

    @Test
    void punctuationInTheQuestionIsNotInterpretedAsQuerySyntax() {
        index("a30", "Artículo 30", "h1", Optional.of(D2015), Optional.empty(), "el plazo se cuenta en días");

        assertThat(search.search("¿Cuál es el plazo? & | ! ( ) ' : *", 5, TODAY)).hasSize(1);
    }

    @Test
    void aNaturalQuestionFindsTheArticleEvenThoughItHoldsWordsNoArticleContains() {
        index("a122", "Artículo 122", "h1", Optional.of(D2015), Optional.empty(),
                "Contra las resoluciones podrá interponerse recurso de alzada en el plazo de un mes.");

        var hits = search.search("¿Cuál es el plazo para recurrir en alzada?", 5, TODAY);

        assertThat(hits).extracting(h -> h.article()).containsExactly("122");
    }

    @Test
    void aFragmentWithMoreDistinctWordsOfTheQuestionRanksHigher() {
        index("a1", "Artículo 1", "h1", Optional.of(D2015), Optional.empty(), "El plazo se cuenta en días.");
        index("a2", "Artículo 2", "h2", Optional.of(D2015), Optional.empty(),
                "El recurso de alzada tiene un plazo de un mes.");

        var hits = search.search("plazo recurso alzada", 5, TODAY);

        assertThat(hits).extracting(h -> h.article()).containsExactly("2", "1");
    }

    @Test
    void aQuestionWithNoWordInCommonWithAnyFragmentFindsNothing() {
        index("a1", "Artículo 1", "h1", Optional.of(D2015), Optional.empty(), "El plazo se cuenta en días.");

        assertThat(search.search("vacaciones funcionario", 5, TODAY)).isEmpty();
    }

    private void index(String blockId, String title, String hash, Optional<LocalDate> from, Optional<LocalDate> until,
                       String text) {
        var version = new ArticleVersion("BOE-A-2015-10565", "Ley 39/2015, de 1 de octubre.", blockId, title,
                from.orElse(D2015), "BOE-A-2015-10565", hash, from, until, text);
        store.replaceFragments(version, List.of(new Fragment(version.reference(), 0, text)));
    }
}
