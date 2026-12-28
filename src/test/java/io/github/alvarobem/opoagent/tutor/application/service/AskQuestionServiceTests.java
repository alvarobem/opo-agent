package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;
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
        var service = new AskQuestionService(() -> CORPUS, (question, articles) -> {
            seen.question = question;
            seen.articles = articles;
            return new ModelAnswer("tres meses", List.of(ART_21));
        });

        var outcome = service.ask("¿plazo?");

        assertThat(seen.question).isEqualTo("¿plazo?");
        assertThat(seen.articles).isEqualTo(CORPUS);
        assertThat(outcome).isInstanceOf(AnswerOutcome.Cited.class);
    }

    @Test
    void abstainWhenTheModelFindsNoSupportInTheCorpus() {
        var service = new AskQuestionService(() -> CORPUS,
                (question, articles) -> new ModelAnswer("Los articulos no permiten responder.", List.of()));

        assertThat(service.ask("¿vacaciones?")).isEqualTo(new AnswerOutcome.Abstained());
    }

    @Test
    void doNotServeAnAnswerWhoseCitationIsNotInTheCorpus() {
        var service = new AskQuestionService(() -> CORPUS,
                (question, articles) -> new ModelAnswer("x", List.of(new ArticleRef("Ley 39/2015", "99"))));

        assertThat(service.ask("¿plazo?")).isInstanceOf(AnswerOutcome.Rejected.class);
    }
}
