package io.github.alvarobem.opoagent.rag.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One version of one article, identified by what ingestion published: norm, block, publication date and content
 * hash. {@code inForceUntil} is exclusive and both dates are empty when the source does not say.
 * {@code amendingNormId} is the BOE document this version was published in.
 */
public record ArticleVersion(
        String normId,
        String normTitle,
        String blockId,
        String blockTitle,
        LocalDate publicationDate,
        String amendingNormId,
        String contentHash,
        Optional<LocalDate> inForceFrom,
        Optional<LocalDate> inForceUntil,
        String text) {

    private static final String ARTICLE_PREFIX = "Artículo ";

    public ArticleVersion {
        requireText(normId, "normId");
        requireText(blockId, "blockId");
        requireText(amendingNormId, "amendingNormId");
        requireText(contentHash, "contentHash");
        requireText(text, "text");
        Objects.requireNonNull(normTitle, "normTitle");
        Objects.requireNonNull(blockTitle, "blockTitle");
        Objects.requireNonNull(publicationDate, "publicationDate");
        Objects.requireNonNull(inForceFrom, "inForceFrom");
        Objects.requireNonNull(inForceUntil, "inForceUntil");
    }

    /**
     * The short name a citation uses: the title up to its first comma, without the final period
     * ({@code Ley 39/2015, de 1 de octubre, del…} gives {@code Ley 39/2015}). An untitled norm falls back to its id.
     */
    public String normName() {
        var title = normTitle.strip();
        int comma = title.indexOf(',');
        var name = (comma < 0 ? title : title.substring(0, comma)).strip();
        if (name.endsWith(".")) {
            name = name.substring(0, name.length() - 1).strip();
        }
        return name.isEmpty() ? normId : name;
    }

    /**
     * What identifies the article inside its norm: the block title without the word "Artículo" ({@code Artículo 30}
     * gives {@code 30}). Provisions keep their whole title ({@code Disposición adicional segunda}). An untitled block
     * falls back to its id.
     */
    public String article() {
        // The BOE uses non-breaking spaces in the laws ("Artículo\u00a030"); the model answers with ordinary ones.
        var title = blockTitle.replace('\u00a0', ' ').strip();
        if (title.regionMatches(true, 0, ARTICLE_PREFIX, 0, ARTICLE_PREFIX.length())) {
            title = title.substring(ARTICLE_PREFIX.length()).strip();
        }
        return title.isEmpty() ? blockId : title;
    }

    /** The article this version is a version of. */
    public ArticleId id() {
        return new ArticleId(normName(), article());
    }

    /** Where this text comes from, as shown in a citation. */
    public String reference() {
        return normName() + " · " + (blockTitle.isBlank() ? blockId : blockTitle.strip());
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
