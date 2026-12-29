package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

import java.util.Objects;

/**
 * What a tool returns when it fails. {@code isError} is always true: it is the explicit discriminator that tells the
 * model (and the loop) this is a failure and not a result, so nobody has to guess it from which fields are present.
 * {@code message} is text written by this code, never an exception message, a stack trace or SQL.
 */
public record ToolError(boolean isError, ErrorCategory errorCategory, boolean isRetryable, String message,
                        String suggestion) implements ToolResponse {

    public ToolError {
        Objects.requireNonNull(errorCategory, "errorCategory");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(suggestion, "suggestion");
    }

    public static ToolError of(ErrorCategory category, String message) {
        return new ToolError(true, category, category.isRetryable(), message, category.suggestion());
    }
}
