package io.github.alvarobem.opoagent.tutor.domain;

/**
 * Result of checking a model answer. Only {@link Cited} carries content from the model.
 *
 * <p>{@link Abstained}: the system worked and the articles do not support an answer. {@link Rejected}: the
 * model broke a rule (for example it cited an article that was not provided).
 */
public sealed interface AnswerOutcome {

    record Cited(CitedAnswer answer) implements AnswerOutcome {
    }

    /** No support in the given articles. Deliberately carries no text: nothing from the model can leak. */
    record Abstained() implements AnswerOutcome {
    }

    record Rejected(String reason) implements AnswerOutcome {
    }
}
