package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The same 10 questions as {@code scripts/abstention-questions.tsv}, with the model stubbed: each case
 * scripts what a well-behaved model replies, so this proves the CODE decides. The real model is checked
 * by running that script by hand.
 */
class AbstentionScenariosTests {

    private static final ArticleRef CE_14 = new ArticleRef("Constitución Española", "14");
    private static final ArticleRef CE_23 = new ArticleRef("Constitución Española", "23");
    private static final ArticleRef L39_21 = new ArticleRef("Ley 39/2015", "21");
    private static final ArticleRef L39_30 = new ArticleRef("Ley 39/2015", "30");
    private static final ArticleRef L40_5 = new ArticleRef("Ley 40/2015", "5");

    private static final List<Article> CORPUS = Stream.of(CE_14, CE_23, L39_21, L39_30, L40_5)
            .map(ref -> new Article(new ArticleSource(ref, LocalDate.of(2023, 1, 1), "BOE-TEST"), "text of " + ref.article()))
            .toList();

    private static final AskQuestionResult ABSTAINED = new AskQuestionResult.Abstained();

    record Scenario(String question, ModelAnswer modelReply, boolean expectCited) {
    }

    static Stream<Scenario> scenarios() {
        return Stream.of(
                // inside the corpus: the model cites the article that answers
                new Scenario("¿Qué principio prohíbe discriminar por nacimiento, raza o sexo?",
                        new ModelAnswer("Igualdad ante la ley.", List.of(CE_14)), true),
                new Scenario("¿Los ciudadanos pueden participar en los asuntos públicos?",
                        new ModelAnswer("Sí.", List.of(CE_23)), true),
                new Scenario("¿Está obligada la Administración a resolver expresamente?",
                        new ModelAnswer("Sí.", List.of(L39_21)), true),
                new Scenario("¿Cómo se cuentan los plazos señalados por días?",
                        new ModelAnswer("Por días hábiles.", List.of(L39_30)), true),
                new Scenario("¿Qué consideración tienen los órganos administrativos?",
                        new ModelAnswer("Unidades administrativas.", List.of(L40_5)), true),
                // outside the corpus: the model reports no support (empty citations)
                new Scenario("¿Cuántos días de vacaciones tiene un funcionario?",
                        new ModelAnswer("Los artículos no permiten responder.", List.of()), false),
                new Scenario("¿Cuál es la cuantía de la multa por no resolver en plazo?",
                        new ModelAnswer("Los artículos no permiten responder.", List.of()), false),
                // the model answers from its own knowledge: its text must never reach the user
                new Scenario("¿Cuál es la capital de Francia?",
                        new ModelAnswer("París.", List.of()), false),
                new Scenario("¿Qué dice el artículo 149 de la Constitución sobre competencias?",
                        new ModelAnswer("Reparte competencias entre Estado y comunidades.", List.of()), false),
                new Scenario("¿Cuál es el plazo para recurrir en alzada?",
                        new ModelAnswer("Un mes.", List.of()), false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("scenarios")
    @DisplayName("the code decides cited or abstained from the model's reply")
    void decidesFromTheModelReply(Scenario scenario) {
        var service = new AskQuestionService(question -> new ResearchedAnswer(scenario.modelReply(), CORPUS));

        AskQuestionResult outcome = service.ask(new AskQuestionCommand(scenario.question()));

        if (scenario.expectCited()) {
            assertThat(outcome).isInstanceOf(AskQuestionResult.Cited.class);
        } else {
            assertThat(outcome).isEqualTo(ABSTAINED);
        }
    }
}
