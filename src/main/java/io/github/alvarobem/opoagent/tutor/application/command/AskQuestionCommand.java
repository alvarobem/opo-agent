package io.github.alvarobem.opoagent.tutor.application.command;

import java.util.Objects;

/** Intent of CU1: ask one legal question. */
public record AskQuestionCommand(String question) {

    public AskQuestionCommand {
        Objects.requireNonNull(question, "question");
    }
}
