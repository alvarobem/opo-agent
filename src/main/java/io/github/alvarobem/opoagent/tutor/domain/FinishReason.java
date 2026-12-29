package io.github.alvarobem.opoagent.tutor.domain;

/**
 * Why the model stopped. Closed set of known reasons plus {@link Unknown}, which keeps the raw
 * provider value so the code that controls the loop decides what to do with it.
 */
public sealed interface FinishReason {

    /** Builds a reason from the provider value, ignoring case; anything unrecognised keeps its raw value. */
    static FinishReason from(String raw) {
        if (raw != null) {
            for (Known known : Known.values()) {
                if (known.name().equalsIgnoreCase(raw)) {
                    return known;
                }
            }
        }
        return new Unknown(raw);
    }

    /**
     * What the tool loop does when the model stopped for this reason. The loop is controlled by this, never by
     * parsing the model's text. A reason the code does not know must not be guessed.
     */
    default LoopDecision loopDecision() {
        return switch (this) {
            case Known.END_TURN -> LoopDecision.FINISH;
            case Known.TOOL_USE -> LoopDecision.RUN_TOOLS;
            // Cut off or refused: there is no complete answer to parse, so the loop must not go on.
            case Known.MAX_TOKENS, Known.REFUSAL -> LoopDecision.FAIL;
            // A reason the code does not know is never guessed: fail closed.
            case Unknown unknown -> LoopDecision.FAIL;
        };
    }

    enum Known implements FinishReason {
        END_TURN, MAX_TOKENS, TOOL_USE, REFUSAL
    }

    /** @param raw the provider value as received; null when the provider reported none */
    record Unknown(String raw) implements FinishReason {
    }
}
