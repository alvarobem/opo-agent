package io.github.alvarobem.opoagent.tutor.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerCheckerTests {

    private static final ArticleRef ART_21 = new ArticleRef("Ley 39/2015", "21");
    private static final List<Article> GIVEN = List.of(
            new Article(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565", "text 21"));

    @Test
    void anAnswerCitingOnlyProvidedArticlesHasNoViolation() {
        assertThat(AnswerChecker.violation(new ModelAnswer("x", List.of(ART_21)), GIVEN)).isEmpty();
    }

    @Test
    void rejectsACitationThatWasNotProvided() {
        var invented = new ArticleRef("Ley 39/2015", "99");

        var violation = AnswerChecker.violation(new ModelAnswer("x", List.of(ART_21, invented)), GIVEN);

        assertThat(violation).hasValueSatisfying(reason -> assertThat(reason).contains("not provided").contains("99"));
    }

    @Test
    void rejectsAnAnswerWithoutCitations() {
        assertThat(AnswerChecker.violation(new ModelAnswer("lo se de memoria", List.of()), GIVEN)).isPresent();
    }
}
