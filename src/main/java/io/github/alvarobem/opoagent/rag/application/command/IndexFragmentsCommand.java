package io.github.alvarobem.opoagent.rag.application.command;

/** {@code maxChars} is the size limit of a fragment, see {@code ArticleText#split}. */
public record IndexFragmentsCommand(int maxChars) {

    public IndexFragmentsCommand {
        if (maxChars <= 0) {
            throw new IllegalArgumentException("maxChars must be positive");
        }
    }
}
