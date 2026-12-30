package io.github.alvarobem.opoagent.rag.application.port.in;

/**
 * The corpus could not be read or written because the store did not answer. Declared by the input ports of this
 * module so that a caller in another module can handle the failure without knowing which infrastructure failed.
 */
public class CorpusUnavailableException extends RuntimeException {

    public CorpusUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
