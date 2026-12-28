package io.github.alvarobem.opoagent.ingestion.application.port.out;

/** A failed access to the BOE. A failed access is never an empty result: callers decide on {@link #kind()}. */
public class BoeAccessException extends RuntimeException {

    public enum Kind {
        /** The norm or block does not exist (HTTP 404). Retrying will not help. */
        NOT_FOUND(false),
        /** The BOE refused the request (other 4xx). A bug on our side; retrying will not help. */
        REJECTED(false),
        /** A 5xx or a network failure. Retrying later may help. */
        UNAVAILABLE(true),
        /** A 200 whose body is not what the contract says. */
        MALFORMED_RESPONSE(false);

        private final boolean retryable;

        Kind(boolean retryable) {
            this.retryable = retryable;
        }
    }

    private final Kind kind;

    public BoeAccessException(Kind kind, String message, Throwable cause) {
        super(kind + ": " + message, cause);
        this.kind = kind;
    }

    public BoeAccessException(Kind kind, String message) {
        this(kind, message, null);
    }

    public Kind kind() {
        return kind;
    }

    public boolean isRetryable() {
        return kind.retryable;
    }
}
