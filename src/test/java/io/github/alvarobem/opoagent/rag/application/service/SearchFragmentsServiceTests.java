package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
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

    private final List<Object[]> calls = new ArrayList<>();

    @Test
    void searchesTheTextAndLimitOfTheQueryOnTheDateOfTheClock() {
        var service = new SearchFragmentsService((text, topK, date) -> {
            calls.add(new Object[]{text, topK, date});
            return List.of();
        }, CLOCK);

        service.search(new SearchFragmentsQuery(" plazos por días ", 5));

        assertThat(calls).hasSize(1);
        assertThat(calls.getFirst()).containsExactly("plazos por días", 5, LocalDate.of(2026, 12, 28));
    }

    @Test
    void returnsTheHitsInTheOrderTheStoreGaveThemWithTheirCitationFields() {
        var best = new RetrievedFragment("Ley 39/2015", "30", LocalDate.of(2015, 10, 2), "BOE-A-2015-10565",
                "Artículo 30. Cómputo de plazos.", 0, 0.56);
        var second = new RetrievedFragment("Ley 39/2015", "80", LocalDate.of(2015, 10, 2), "BOE-A-2015-10565",
                "Artículo 80. Emisión de informes.", 0, 0.32);
        var service = new SearchFragmentsService((text, topK, date) -> List.of(best, second), CLOCK);

        var result = service.search(new SearchFragmentsQuery("plazos", 5));

        assertThat(result.fragments()).extracting(h -> h.article()).containsExactly("30", "80");
        var hit = result.fragments().getFirst();
        assertThat(hit.norm()).isEqualTo("Ley 39/2015");
        assertThat(hit.versionDate()).isEqualTo(LocalDate.of(2015, 10, 2));
        assertThat(hit.boeId()).isEqualTo("BOE-A-2015-10565");
        assertThat(hit.text()).isEqualTo("Artículo 30. Cómputo de plazos.");
        assertThat(hit.rank()).isEqualTo(0.56);
    }

    @Test
    void nothingMatchingGivesAnEmptyResultNotAnError() {
        var service = new SearchFragmentsService((text, topK, date) -> List.of(), CLOCK);

        assertThat(service.search(new SearchFragmentsQuery("asdf", 5)).fragments()).isEmpty();
    }
}
