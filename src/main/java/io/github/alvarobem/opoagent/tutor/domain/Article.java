package io.github.alvarobem.opoagent.tutor.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One article as loaded from the corpus.
 *
 * @param versionDate date of the article version the text belongs to
 * @param boeId       BOE document the version was published in
 */
public record Article(ArticleRef ref, LocalDate versionDate, String boeId, String text) {

    public Article {
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(versionDate, "versionDate");
        Objects.requireNonNull(boeId, "boeId");
        Objects.requireNonNull(text, "text");
    }
}
