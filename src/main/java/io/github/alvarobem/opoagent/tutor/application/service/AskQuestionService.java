package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import io.github.alvarobem.opoagent.tutor.application.port.in.AskQuestionUseCase;
import io.github.alvarobem.opoagent.tutor.application.port.out.AnswerGeneratorPort;
import io.github.alvarobem.opoagent.tutor.application.port.out.ArticleSourcePort;
import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.Citation;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
class AskQuestionService implements AskQuestionUseCase {

    private final ArticleSourcePort articles;
    private final AnswerGeneratorPort generator;

    @Override
    public AskQuestionResult ask(AskQuestionCommand command) {
        List<Article> given = articles.findRelevant(command.question());
        if (given.isEmpty()) {
            return new AskQuestionResult.Abstained();
        }
        ModelAnswer answer = generator.generate(command.question(), given);
        return toResult(answer.decide(given));
    }

    private static AskQuestionResult toResult(AnswerOutcome outcome) {
        return switch (outcome) {
            case AnswerOutcome.Cited cited -> new AskQuestionResult.Cited(
                    cited.answer().text(),
                    cited.answer().citations().stream().map(AskQuestionService::toSource).toList());
            case AnswerOutcome.Abstained abstained -> new AskQuestionResult.Abstained();
            case AnswerOutcome.Rejected rejected -> new AskQuestionResult.Rejected(rejected.reason());
        };
    }

    private static AskQuestionResult.Source toSource(Citation citation) {
        return new AskQuestionResult.Source(citation.ref().norm(), citation.ref().article(),
                citation.versionDate(), citation.boeId());
    }
}
