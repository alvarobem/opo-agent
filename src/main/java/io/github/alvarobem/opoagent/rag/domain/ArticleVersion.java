package io.github.alvarobem.opoagent.rag.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One version of one article, identified by what ingestion published: norm, block, publication date and content
 * hash. {@code inForceUntil} is exclusive and both dates are empty when the source does not say.
 */
public record ArticleVersion(
        String normId,
        String normTitle,
        String blockId,
        String blockTitle,
        LocalDate publicationDate,
        String contentHash,
        Optional<LocalDate> inForceFrom,
        Optional<LocalDate> inForceUntil,
        String text) {

    public ArticleVersion {
        requireText(normId, "normId");
        requireText(blockId, "blockId");
        requireText(contentHash, "contentHash");
        requireText(text, "text");
        Objects.requireNonNull(normTitle, "normTitle");
        Objects.requireNonNull(blockTitle, "blockTitle");
        Objects.requireNonNull(publicationDate, "publicationDate");
        Objects.requireNonNull(inForceFrom, "inForceFrom");
        Objects.requireNonNull(inForceUntil, "inForceUntil");
    }

    /** Where this text comes from, as shown in a citation: the norm and the article (or the block id if untitled). */
    public String reference() {
        var norm = normTitle.isBlank() ? normId : normTitle;
        var article = blockTitle.isBlank() ? blockId : blockTitle;
        return norm + " · " + article;
    }

    public List<Fragment> fragments(int maxChars) {
        return new ArticleText(reference(), text).split(maxChars);
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
