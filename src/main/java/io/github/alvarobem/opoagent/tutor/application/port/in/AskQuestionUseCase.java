package io.github.alvarobem.opoagent.tutor.application.port.in;

/** CU1: ask a legal question and get an answer with citations. */
import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;

public interface AskQuestionUseCase {

    AskQuestionResult ask(AskQuestionCommand command);
}
