package io.github.alvarobem.opoagent.rag.domain;

/**
 * A piece of one article that is indexed and retrieved on its own. {@code reference} says where it comes from
 * (norm and article) and {@code position} is its order inside the article, starting at 0.
 */
public record Fragment(String reference, int position, String text) {

    public Fragment {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("A fragment needs the reference of its article");
        }
        if (position < 0) {
            throw new IllegalArgumentException("A fragment position cannot be negative");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A fragment needs text");
        }
    }
}
