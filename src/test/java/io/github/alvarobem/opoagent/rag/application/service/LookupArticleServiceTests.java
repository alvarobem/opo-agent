package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.in.CorpusUnavailableException;
import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.domain.ArticleId;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LookupArticleServiceTests {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);

    private final List<Object[]> calls = new ArrayList<>();

    private static RetrievedFragment fragment(int position, String text) {
        return new RetrievedFragment("Ley 39/2015", "122", D2015, "BOE-A-2015-10565", text, position, 0);
    }

    @Test
    void aQuestionWithoutAReferenceIsLeftToTheSearchAndTheStoreIsNotAsked() {
        var service = new LookupArticleService((reference, date) -> {
            calls.add(new Object[]{reference, date});
            return List.of();
        }, CLOCK);

        var result = service.lookup(new LookupArticleQuery("¿Cómo se cuentan los plazos?"));

        assertThat(result).isInstanceOf(LookupArticleResult.NoReference.class);
        assertThat(calls).isEmpty();
    }

    @Test
    void aReferenceIsLookedUpOnTheDateOfTheClock() {
        var service = new LookupArticleService((reference, date) -> {
            calls.add(new Object[]{reference, date});
            return List.of(fragment(0, "Artículo 122. Plazos."));
        }, CLOCK);

        service.lookup(new LookupArticleQuery("art. 122 de la 39/2015"));

        assertThat(calls).hasSize(1);
        assertThat(calls.getFirst()).containsExactly(new ArticleId("Ley 39/2015", "122"),
                LocalDate.of(2026, 12, 28));
    }

    @Test
    void theFoundFragmentsKeepTheirCitationFieldsAndOrder() {
        var service = new LookupArticleService((reference, date) ->
                List.of(fragment(0, "Artículo 122. Plazos."), fragment(1, "2. Y plazos.")), CLOCK);

        var result = service.lookup(new LookupArticleQuery("art. 122 de la 39/2015"));

        var found = (LookupArticleResult.Found) result;
        assertThat(found.fragments()).extracting(h -> h.position()).containsExactly(0, 1);
        var hit = found.fragments().getFirst();
        assertThat(hit.norm()).isEqualTo("Ley 39/2015");
        assertThat(hit.article()).isEqualTo("122");
        assertThat(hit.versionDate()).isEqualTo(D2015);
        assertThat(hit.boeId()).isEqualTo("BOE-A-2015-10565");
        assertThat(hit.text()).isEqualTo("Artículo 122. Plazos.");
    }

    @Test
    void theStoreFailureReachesTheCallerUntranslated() {
        var failure = new CorpusUnavailableException("The corpus did not answer.", new RuntimeException("db down"));
        var service = new LookupArticleService((reference, date) -> {
            throw failure;
        }, CLOCK);

        assertThatThrownBy(() -> service.lookup(new LookupArticleQuery("art. 122 de la 39/2015")))
                .isSameAs(failure);
    }

    @Test
    void aReferenceTheCorpusDoesNotHaveIsNotFoundNotAnEmptyAnswer() {
        var service = new LookupArticleService((reference, date) -> List.of(), CLOCK);

        var result = service.lookup(new LookupArticleQuery("art. 9999 de la 39/2015"));

        assertThat(result).isInstanceOf(LookupArticleResult.NotFound.class);
    }
}
