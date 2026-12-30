package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AskQuestionServiceTests {

    private static final ArticleRef ART_21 = new ArticleRef("Ley 39/2015", "21");
    private static final List<Article> CONSULTED =
            List.of(new Article(new ArticleSource(ART_21, LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"), "text"));

    @Test
    void serveTheAnswerWhenItCitesAnArticleTheToolsReturned() {
        var service = new AskQuestionService(
                question -> new ResearchedAnswer(new ModelAnswer("tres meses", List.of(ART_21)), CONSULTED));

        var outcome = service.ask(new AskQuestionCommand("¿plazo?"));

        assertThat(outcome).isEqualTo(new AskQuestionResult.Cited("tres meses", List.of(
                new AskQuestionResult.Source("Ley 39/2015", "21", LocalDate.of(2023, 1, 1), "BOE-A-2015-10565"))));
    }

    @Test
    void abstainWhenTheModelCitesNothing() {
        var service = new AskQuestionService(question -> new ResearchedAnswer(
                new ModelAnswer("Los articulos no permiten responder.", List.of()), CONSULTED));

        assertThat(service.ask(new AskQuestionCommand("¿vacaciones?"))).isEqualTo(new AskQuestionResult.Abstained());
    }

    @Test
    void doNotServeAnAnswerWhoseCitationWasNotReturnedByTheTools() {
        var service = new AskQuestionService(question -> new ResearchedAnswer(
                new ModelAnswer("x", List.of(new ArticleRef("Ley 39/2015", "99"))), CONSULTED));

        assertThat(service.ask(new AskQuestionCommand("¿plazo?"))).isInstanceOf(AskQuestionResult.Rejected.class);
    }

    @Test
    void doNotServeACitedAnswerWhenTheModelNeverCalledATool() {
        var service = new AskQuestionService(question -> new ResearchedAnswer(
                new ModelAnswer("from memory", List.of(ART_21)), List.of()));

        assertThat(service.ask(new AskQuestionCommand("¿plazo?"))).isInstanceOf(AskQuestionResult.Rejected.class);
    }

    @Test
    void handTheQuestionToTheResearcher() {
        var seen = new Object() { String question; };
        var service = new AskQuestionService(question -> {
            seen.question = question;
            return new ResearchedAnswer(new ModelAnswer("x", List.of()), List.of());
        });

        service.ask(new AskQuestionCommand("¿plazo para recurrir?"));

        assertThat(seen.question).isEqualTo("¿plazo para recurrir?");
    }
}
