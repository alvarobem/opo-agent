package io.github.alvarobem.opoagent.rag.application.service;

/** {@code maxChars} is the size limit of a fragment, see {@code ArticleText#split}. */
public record IndexFragmentsSettings(int maxChars) {

    public IndexFragmentsSettings {
        if (maxChars <= 0) {
            throw new IllegalArgumentException("maxChars must be positive");
        }
    }
}
