package io.github.alvarobem.opoagent.tutor.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CitedAnswerTests {

    private static final ArticleRef ART_21 = new ArticleRef("Ley 39/2015", "21");
    private static final ArticleRef ART_22 = new ArticleRef("Ley 39/2015", "22");
    private static final List<Article> GIVEN = List.of(
            new Article(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"), "text 21"),
            new Article(new ArticleSource(ART_22, LocalDate.of(2022, 6, 1), "BOE-A-2015-10565"), "text 22"));

    @Test
    void completesDateAndBoeFromTheCorpusNotFromTheModel() {
        var answer = CitedAnswer.from(new ModelAnswer("tres meses", List.of(ART_21)), GIVEN);

        assertThat(answer).isEqualTo(new CitedAnswer("tres meses",
                List.of(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"))));
    }

    @Test
    void citesEachArticleOnceEvenIfTheModelRepeatsIt() {
        var answer = CitedAnswer.from(new ModelAnswer("x", List.of(ART_21, ART_22, ART_21)), GIVEN);

        assertThat(answer.citations()).extracting(ArticleSource::ref).containsExactly(ART_21, ART_22);
    }

    @Test
    void refusesToResolveAnArticleThatWasNotProvided() {
        var answer = new ModelAnswer("x", List.of(new ArticleRef("Ley 39/2015", "99")));

        assertThatThrownBy(() -> CitedAnswer.from(answer, GIVEN)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void severalFragmentsOfTheSameArticleResolveToOneCitationFromTheFirst() {
        var best = new Article(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"), "first fragment");
        var other = new Article(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"), "second fragment");

        var answer = CitedAnswer.from(new ModelAnswer("x", List.of(ART_21)), List.of(best, other));

        assertThat(answer.citations()).containsExactly(
                new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"));
    }

    @Test
    void citesEveryVersionOfACitedArticleThatTheModelWasGiven() {
        var old = new ArticleSource(ART_21, LocalDate.of(2015, 10, 2), "BOE-A-2015-10565");
        var current = new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2023-1");
        var given = List.of(new Article(old, "old"), new Article(current, "new"), new Article(old, "again"));

        var answer = CitedAnswer.from(new ModelAnswer("x", List.of(ART_21)), given);

        assertThat(answer.citations()).containsExactly(old, current);
        assertThat(new ModelAnswer("x", List.of(ART_21)).decide(given)).isEqualTo(
                new AnswerOutcome.Cited(answer));
    }
}
