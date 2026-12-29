package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AskQuestionServiceTests {

    private static final ArticleRef ART_21 = new ArticleRef("Ley 39/2015", "21");
    private static final List<Article> CORPUS =
            List.of(new Article(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565", "text"));

    @Test
    void giveTheModelTheCorpusAndCheckItsAnswer() {
        var seen = new Object() { String question; List<Article> articles; };
        var service = new AskQuestionService(question -> CORPUS, (question, articles) -> {
            seen.question = question;
            seen.articles = articles;
            return new ModelAnswer("tres meses", List.of(ART_21));
        });

        var outcome = service.ask(new AskQuestionCommand("¿plazo?"));

        assertThat(seen.question).isEqualTo("¿plazo?");
        assertThat(seen.articles).isEqualTo(CORPUS);
        assertThat(outcome).isEqualTo(new AskQuestionResult.Cited("tres meses", List.of(
                new AskQuestionResult.Source("Ley 39/2015", "21", LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"))));
    }

    @Test
    void abstainWhenTheModelFindsNoSupportInTheCorpus() {
        var service = new AskQuestionService(question -> CORPUS,
                (question, articles) -> new ModelAnswer("Los articulos no permiten responder.", List.of()));

        assertThat(service.ask(new AskQuestionCommand("¿vacaciones?"))).isEqualTo(new AskQuestionResult.Abstained());
    }

    @Test
    void doNotServeAnAnswerWhoseCitationIsNotInTheCorpus() {
        var service = new AskQuestionService(question -> CORPUS,
                (question, articles) -> new ModelAnswer("x", List.of(new ArticleRef("Ley 39/2015", "99"))));

        assertThat(service.ask(new AskQuestionCommand("¿plazo?"))).isInstanceOf(AskQuestionResult.Rejected.class);
    }

    @Test
    void abstainWithoutAskingTheModelWhenNothingRelevantWasFound() {
        var service = new AskQuestionService(question -> List.of(), (question, articles) -> {
            throw new AssertionError("the model must not be called without articles");
        });

        assertThat(service.ask(new AskQuestionCommand("¿vacaciones?"))).isEqualTo(new AskQuestionResult.Abstained());
    }

    @Test
    void askTheSourceForTheArticlesOfThisQuestion() {
        var seen = new Object() { String question; };
        var service = new AskQuestionService(question -> {
            seen.question = question;
            return CORPUS;
        }, (question, articles) -> new ModelAnswer("x", List.of()));

        service.ask(new AskQuestionCommand("¿plazo para recurrir?"));

        assertThat(seen.question).isEqualTo("¿plazo para recurrir?");
    }
}
