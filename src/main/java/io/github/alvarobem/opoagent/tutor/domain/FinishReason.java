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

    enum Known implements FinishReason {
        END_TURN, MAX_TOKENS, TOOL_USE, REFUSAL
    }

    /** @param raw the provider value as received; null when the provider reported none */
    record Unknown(String raw) implements FinishReason {
    }
}
