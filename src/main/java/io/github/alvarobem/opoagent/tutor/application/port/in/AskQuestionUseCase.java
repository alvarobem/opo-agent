package io.github.alvarobem.opoagent.tutor.application.port.in;

import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;

/** CU1: ask a legal question and get an answer with citations. */
public interface AskQuestionUseCase {

    AnswerOutcome ask(String question);
}
