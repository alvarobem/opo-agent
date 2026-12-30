package io.github.alvarobem.opoagent.tutor.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ModelAnswerTests {

    private static final ArticleRef ART_21 = new ArticleRef("Ley 39/2015", "21");
    private static final List<Article> GIVEN = List.of(
            new Article(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"), "text 21"));

    @Test
    void decideServesAnAnswerThatCitesOnlyProvidedArticles() {
        var outcome = new ModelAnswer("tres meses", List.of(ART_21)).decide(GIVEN);

        assertThat(outcome).isInstanceOf(AnswerOutcome.Cited.class);
    }

    @Test
    void decideAbstainsWhenTheModelCitesNothing() {
        var outcome = new ModelAnswer("lo se de memoria", List.of()).decide(GIVEN);

        assertThat(outcome).isEqualTo(new AnswerOutcome.Abstained());
    }

    @Test
    void decideRejectsACitationThatWasNotProvided() {
        var invented = new ArticleRef("Ley 39/2015", "99");

        var outcome = new ModelAnswer("x", List.of(invented)).decide(GIVEN);

        assertThat(outcome).isInstanceOfSatisfying(AnswerOutcome.Rejected.class,
                rejected -> assertThat(rejected.reason()).contains("not provided").contains("99"));
    }
}
