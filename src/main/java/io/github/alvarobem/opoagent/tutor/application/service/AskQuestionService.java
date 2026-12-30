package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.port.in.AskQuestionUseCase;
import io.github.alvarobem.opoagent.tutor.application.port.out.AnswerResearcherPort;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class AskQuestionService implements AskQuestionUseCase {

    private final AnswerResearcherPort researcher;

    @Override
    public AskQuestionResult ask(AskQuestionCommand command) {
        ResearchedAnswer researched = researcher.research(command.question());
        // The claim is checked against what the tools returned, never against what the model says it read.
        return toResult(researched.answer().decide(researched.consulted()));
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

    private static AskQuestionResult.Source toSource(ArticleSource citation) {
        return new AskQuestionResult.Source(citation.ref().norm(), citation.ref().article(),
                citation.versionDate(), citation.boeId());
    }
}
