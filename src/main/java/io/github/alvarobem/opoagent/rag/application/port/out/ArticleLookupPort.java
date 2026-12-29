package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.ArticleReference;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;

import java.time.LocalDate;
import java.util.List;

/** Exact lookup of one article among the stored fragments. */
public interface ArticleLookupPort {

    /**
     * Every fragment, by position, of the version of {@code reference} in force on {@code onDate}; empty when there
     * is none. In force means the same as in {@link FullTextSearchPort}. If more than one version is in force, only
     * the one that started last is returned, so an article is never a mix of two versions. The norm and the article
     * must match as written, ignoring case.
     */
    List<RetrievedFragment> find(ArticleReference reference, LocalDate onDate);
}
