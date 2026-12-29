package io.github.alvarobem.opoagent.rag.domain;

/** A stored fragment that has no embedding yet. */
public record FragmentToEmbed(long id, String text) {

    public FragmentToEmbed {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A fragment to embed needs text");
        }
    }
}
