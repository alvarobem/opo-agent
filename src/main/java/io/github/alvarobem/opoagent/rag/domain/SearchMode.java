package io.github.alvarobem.opoagent.rag.domain;

import java.util.Arrays;
import java.util.Locale;

/** How a question is searched: by words, by meaning, or both fused. */
public enum SearchMode {
    FULLTEXT, VECTOR, HYBRID;

    /** Reads the configured name, ignoring case ({@code hybrid}, {@code HYBRID}). */
    public static SearchMode parse(String name) {
        var wanted = name == null ? "" : name.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(mode -> mode.name().equals(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown search mode '" + name + "'; use fulltext, vector or hybrid"));
    }
}
