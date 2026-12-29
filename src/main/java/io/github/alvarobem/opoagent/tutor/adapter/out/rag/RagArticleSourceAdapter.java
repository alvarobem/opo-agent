package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.application.port.out.ArticleSourcePort;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * The articles the model may use come from the rag module, through its input ports. A question that names one article
 * ("art. 122 de la 39/2015") is answered from exactly that article; any other question gets the best fragments the
 * search finds. The fragments of one article are assembled into a single {@link Article}, so the model sees each
 * article once and not as several unrelated pieces.
 */
@Component
@ConditionalOnProperty(name = "opo.chat.source", havingValue = "corpus", matchIfMissing = true)
@RequiredArgsConstructor
class RagArticleSourceAdapter implements ArticleSourcePort {

    /** Placed between two fragments of the same article when the text between them was not retrieved. */
    static final String OMISSION = "[…]";

    private final LookupArticleUseCase lookup;
    private final SearchFragmentsUseCase search;

    @Value("${opo.chat.top-k}")
    private final int topK;

    @Override
    public List<Article> findRelevant(String question) {
        LookupArticleQuery lookupArticleQuery = new LookupArticleQuery(question);
        return switch (lookup.lookup(lookupArticleQuery)) {
            case LookupArticleResult.Found found -> assemble(found.fragments());
            // The person asked for that article: another one, found by search, would be a wrong answer.
            case LookupArticleResult.NotFound notFound -> List.of();
            case LookupArticleResult.NoReference noReference ->
                    assemble(search.search(new SearchFragmentsQuery(question, topK)).fragments());
        };
    }

    /**
     * Turns the retrieved fragments (best first) into one article per article.
     *
     * <ul>
     *   <li>Articles keep the order in which their best fragment arrived.</li>
     *   <li>Inside an article the fragments go by {@code position}, not by relevance.</li>
     *   <li>Consecutive positions are joined with a line break; if some position is missing between two fragments,
     *       {@link #OMISSION} goes on its own line between them.</li>
     * </ul>
     */
    static List<Article> assemble(List<Hit> hits) {
        Map<ArticleRef, List<Hit>> byArticle = new LinkedHashMap<>();
        for (Hit hit : hits) {
            byArticle.computeIfAbsent(new ArticleRef(hit.norm(), hit.article()), k -> new ArrayList<>()).add(hit);
        }
        return byArticle.entrySet().stream()
                .map(entry -> toArticle(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static Article toArticle(ArticleRef ref, List<Hit> fragments) {
        List<Hit> ordered = fragments.stream().sorted(Comparator.comparingInt(Hit::position)).toList();
        StringBuilder text = new StringBuilder(ordered.getFirst().text());
        for (int i = 1; i < ordered.size(); i++) {
            boolean consecutive = ordered.get(i).position() == ordered.get(i - 1).position() + 1;
            text.append(consecutive ? "\n" : "\n" + OMISSION + "\n").append(ordered.get(i).text());
        }
        Hit first = fragments.getFirst();
        return new Article(ref, first.versionDate(), first.boeId(), text.toString());
    }
}
