package io.github.alvarobem.opoagent.tutor.domain;

/** Result of checking a model answer. Only {@link Cited} may be shown to the user. */
public sealed interface AnswerOutcome {

    record Cited(CitedAnswer answer) implements AnswerOutcome {
    }

    record Rejected(String reason) implements AnswerOutcome {
    }
}
