package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.out.FullTextSearchPort;
import io.github.alvarobem.opoagent.rag.application.port.out.VectorSearchPort;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.domain.ReciprocalRankFusion;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import io.github.alvarobem.opoagent.rag.domain.SearchMode;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchFragmentsServiceTests {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);

    private final List<Object[]> fullTextCalls = new ArrayList<>();
    private final List<Object[]> vectorCalls = new ArrayList<>();

    private static RetrievedFragment fragment(String article, double rank) {
        return new RetrievedFragment("Ley 39/2015", article, D2015, "BOE-A-2015-10565",
                "Artículo " + article + ".", 0, rank);
    }

    private SearchFragmentsService service(SearchMode mode, List<RetrievedFragment> fullText,
                                           List<RetrievedFragment> vector) {
        FullTextSearchPort fullTextPort = (text, topK, date) -> {
            fullTextCalls.add(new Object[]{text, topK, date});
            return fullText;
        };
        VectorSearchPort vectorPort = (text, topK, date) -> {
            vectorCalls.add(new Object[]{text, topK, date});
            return vector;
        };
        return new SearchFragmentsService(fullTextPort, vectorPort, new ReciprocalRankFusion(60), mode, CLOCK);
    }

    @Test
    void searchesTheTextAndLimitOfTheQueryOnTheDateOfTheClock() {
        var service = service(SearchMode.FULLTEXT, List.of(), List.of());

        service.search(new SearchFragmentsQuery(" plazos por días ", 5));

        assertThat(fullTextCalls).hasSize(1);
        assertThat(fullTextCalls.getFirst()).containsExactly("plazos por días", 5, LocalDate.of(2026, 12, 28));
    }

    @Test
    void returnsTheHitsInTheOrderTheStoreGaveThemWithTheirCitationFields() {
        var best = new RetrievedFragment("Ley 39/2015", "30", D2015, "BOE-A-2015-10565",
                "Artículo 30. Cómputo de plazos.", 0, 0.56);
        var second = new RetrievedFragment("Ley 39/2015", "80", D2015, "BOE-A-2015-10565",
                "Artículo 80. Emisión de informes.", 0, 0.32);
        var service = service(SearchMode.FULLTEXT, List.of(best, second), List.of());

        var result = service.search(new SearchFragmentsQuery("plazos", 5));

        assertThat(result.fragments()).extracting(h -> h.article()).containsExactly("30", "80");
        var hit = result.fragments().getFirst();
        assertThat(hit.norm()).isEqualTo("Ley 39/2015");
        assertThat(hit.versionDate()).isEqualTo(D2015);
        assertThat(hit.boeId()).isEqualTo("BOE-A-2015-10565");
        assertThat(hit.text()).isEqualTo("Artículo 30. Cómputo de plazos.");
        assertThat(hit.rank()).isEqualTo(0.56);
    }

    @Test
    void nothingMatchingGivesAnEmptyResultNotAnError() {
        var service = service(SearchMode.FULLTEXT, List.of(), List.of());

        assertThat(service.search(new SearchFragmentsQuery("asdf", 5)).fragments()).isEmpty();
    }

    @Test
    void fullTextModeNeverAsksTheVectorSearch() {
        service(SearchMode.FULLTEXT, List.of(fragment("1", 1)), List.of(fragment("2", 1)))
                .search(new SearchFragmentsQuery("plazos", 5));

        assertThat(vectorCalls).isEmpty();
    }

    @Test
    void vectorModeAnswersFromTheVectorSearchOnlyOnTheDateOfTheClock() {
        var service = service(SearchMode.VECTOR, List.of(fragment("1", 1)), List.of(fragment("2", 0.8)));

        var result = service.search(new SearchFragmentsQuery("plazos", 5));

        assertThat(result.fragments()).extracting(h -> h.article()).containsExactly("2");
        assertThat(fullTextCalls).isEmpty();
        assertThat(vectorCalls.getFirst()).containsExactly("plazos", 5, LocalDate.of(2026, 12, 28));
    }

    @Test
    void hybridModeAsksBothSearchesAndFusesThem() {
        var service = service(SearchMode.HYBRID,
                List.of(fragment("122", 9.0), fragment("112", 5.0)),
                List.of(fragment("121", 0.9), fragment("122", 0.8)));

        var result = service.search(new SearchFragmentsQuery("plazos", 5));

        assertThat(result.fragments()).extracting(h -> h.article()).containsExactly("122", "121", "112");
        assertThat(fullTextCalls.getFirst()).containsExactly("plazos", 5, LocalDate.of(2026, 12, 28));
        assertThat(vectorCalls.getFirst()).containsExactly("plazos", 5, LocalDate.of(2026, 12, 28));
    }

    @Test
    void hybridModeNeverReturnsMoreThanTopK() {
        var service = service(SearchMode.HYBRID,
                List.of(fragment("1", 1), fragment("2", 1)),
                List.of(fragment("3", 1), fragment("4", 1)));

        var result = service.search(new SearchFragmentsQuery("plazos", 3));

        assertThat(result.fragments()).hasSize(3);
    }
}
