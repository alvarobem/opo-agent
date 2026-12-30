package io.github.alvarobem.opoagent.tutor.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Where a piece of text comes from: the article and the version of it that was read. This is what a citation
 * shows to the user; the model only names the article, the rest comes from the corpus (invariant 1).
 *
 * @param versionDate date of the article version the text belongs to
 * @param boeId       BOE document the version was published in
 */
public record ArticleSource(ArticleRef ref, LocalDate versionDate, String boeId) {

    public ArticleSource {
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(versionDate, "versionDate");
        Objects.requireNonNull(boeId, "boeId");
    }
}
