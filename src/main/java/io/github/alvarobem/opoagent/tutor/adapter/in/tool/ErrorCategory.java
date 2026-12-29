package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

/**
 * Why a tool call failed, as a closed set. A category tells the model what to do next, so each one fixes both
 * whether the same call can work later and what to try instead.
 *
 * <p>"Nothing found" is not here on purpose: it is a valid result with an empty list, not a failure.
 */
public enum ErrorCategory {

    /** The system cannot answer right now (for example the database connection was lost). */
    UNAVAILABLE,
    /** An unexpected failure: a bug, not a condition that goes away by waiting. */
    INTERNAL_ERROR,
    /** The model sent an argument the tool cannot use (blank query, missing field). */
    MALFORMED_INPUT;

    /** True when repeating the same call later may succeed. */
    public boolean isRetryable() {
        return switch (this) {
            case UNAVAILABLE, MALFORMED_INPUT -> true;
            case INTERNAL_ERROR -> false;
        };
    }

    /** Short advice for the model: what to do next (fix an argument, wait, use the other tool, stop and escalate). */
    public String suggestion() {
        return switch (this) {
            case UNAVAILABLE -> "Try again if continues to fail, inform the user that the system is unavailable";
            case INTERNAL_ERROR -> "Inform the user that the system is unavailable";
            case MALFORMED_INPUT -> "Check the input and try again";
        };
    }
}
