package io.github.alvarobem.opoagent.tutor.domain;

import java.util.Objects;

/**
 * What a model call returned.
 *
 * @param inputTokens  null when the provider does not report usage
 * @param outputTokens null when the provider does not report usage
 */
public record ModelReply(String text, FinishReason finishReason, Integer inputTokens, Integer outputTokens) {

    public ModelReply {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(finishReason, "finishReason");
    }
}
