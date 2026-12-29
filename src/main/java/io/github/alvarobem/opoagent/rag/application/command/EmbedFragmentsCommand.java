package io.github.alvarobem.opoagent.rag.application.command;

/** {@code batchSize} is how many fragments go to the model in one call, and how much work a crash can lose. */
public record EmbedFragmentsCommand(int batchSize) {

    public EmbedFragmentsCommand {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
    }
}
