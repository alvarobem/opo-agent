package io.github.alvarobem.opoagent.evals;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;

import java.util.List;

/**
 * Retrieves like the chat does, through the rag input ports and with no model: a question that names one article is
 * answered by exact lookup, any other goes to search. The flow mirrors {@code RagArticleSourceAdapter}; if that one
 * changes, change this one too, or the eval measures something the chat no longer does.
 */
final class RagRetriever {

    private final LookupArticleUseCase lookup;
    private final SearchFragmentsUseCase search;
    private final int topK;

    RagRetriever(LookupArticleUseCase lookup, SearchFragmentsUseCase search, int topK) {
        this.lookup = lookup;
        this.search = search;
        this.topK = topK;
    }

    /** One key per retrieved fragment, best first. */
    List<ArticleKey> retrieve(String question) {
        return switch (lookup.lookup(new LookupArticleQuery(question))) {
            case LookupArticleResult.Found found -> keys(found.fragments());
            case LookupArticleResult.NotFound notFound -> List.of();
            case LookupArticleResult.NoReference noReference ->
                    keys(search.search(new SearchFragmentsQuery(question, topK)).fragments());
        };
    }

    private static List<ArticleKey> keys(List<Hit> hits) {
        return hits.stream().map(hit -> new ArticleKey(hit.norm(), hit.article())).toList();
    }
}
