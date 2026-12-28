package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.tutor.application.port.out.ArticleSourcePort;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The articles the model may use are the best fragments the rag module finds for the question, through its input
 * port. Each fragment becomes one {@link Article}; an article that matched in several pieces appears several times.
 */
@Component
@ConditionalOnProperty(name = "opo.chat.source", havingValue = "corpus", matchIfMissing = true)
@RequiredArgsConstructor
class RagArticleSourceAdapter implements ArticleSourcePort {

    private final SearchFragmentsUseCase search;

    @Value("${opo.chat.top-k}")
    private final int topK;

    @Override
    public List<Article> findRelevant(String question) {
        return search.search(new SearchFragmentsQuery(question, topK)).fragments().stream()
                .map(hit -> new Article(new ArticleRef(hit.norm(), hit.article()), hit.versionDate(), hit.boeId(),
                        hit.text()))
                .toList();
    }
}
