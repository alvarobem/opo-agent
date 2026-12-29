package io.github.alvarobem.opoagent.rag.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A fragment found by a search, with what a citation needs. {@code versionDate} is when its version came into force
 * and {@code boeId} the BOE document it was published in. {@code rank} orders the hits of one search only.
 */
public record RetrievedFragment(String norm, String article, LocalDate versionDate, String boeId, String text,
                                int position, double rank) {

    public RetrievedFragment {
        requireText(norm, "norm");
        requireText(article, "article");
        requireText(boeId, "boeId");
        requireText(text, "text");
        Objects.requireNonNull(versionDate, "versionDate");
        if (position < 0) {
            throw new IllegalArgumentException("position must not be negative");
        }
    }

    /**
     * Whether both are the same piece of the same article version. Text and {@code rank} do not take part: the rank
     * only orders the hits of one search, so the same fragment has a different one in each search.
     */
    public boolean sameFragmentAs(RetrievedFragment other) {
        return norm.equals(other.norm)
                && article.equals(other.article)
                && versionDate.equals(other.versionDate)
                && position == other.position;
    }

    /** The same fragment with another rank, for a search that orders its hits differently (for example a fusion). */
    public RetrievedFragment withRank(double newRank) {
        return new RetrievedFragment(norm, article, versionDate, boeId, text, position, newRank);
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
