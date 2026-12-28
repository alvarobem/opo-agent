package io.github.alvarobem.opoagent.rag.application.query;

/**
 * What a caller may ask: a text and how many fragments it wants at most. The date is not part of the query on purpose:
 * the service always searches what is in force today, so no caller can ask for another date by mistake (invariant 5).
 */
public record SearchFragmentsQuery(String text, int topK) {

    public SearchFragmentsQuery {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A search needs text");
        }
        if (topK <= 0) {
            throw new IllegalArgumentException("topK must be positive");
        }
        text = text.strip();
    }
}
