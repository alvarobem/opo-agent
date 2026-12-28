package io.github.alvarobem.opoagent.tutor.domain;

import java.time.LocalDate;

/** A citation resolved against the corpus: the model only names the article, the rest comes from the corpus. */
public record Citation(ArticleRef ref, LocalDate versionDate, String boeId) {

    static Citation of(Article article) {
        return new Citation(article.ref(), article.versionDate(), article.boeId());
    }
}
