package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the fragments the tools returned during a research run into the articles the answer is checked against. The
 * fragments of one article are assembled into a single {@link Article}, so each article is checked once and not as
 * several unrelated pieces.
 */
@Component
public class FragmentsAssembler {

    /** Placed between two fragments of the same article when the text between them was not retrieved. */
    static final String OMISSION = "[…]";

    /**
     * Turns the retrieved fragments into one article per article.
     *
     * <ul>
     *   <li>Articles keep the order in which their first fragment arrived.</li>
     *   <li>Inside an article the fragments go by {@code position}, not by relevance.</li>
     *   <li>The same fragment returned twice (two searches) counts once.</li>
     *   <li>Consecutive positions are joined with a line break; if some position is missing between two fragments,
     *       {@link #OMISSION} goes on its own line between them.</li>
     * </ul>
     */
    public List<Article> assemble(List<Hit> hits) {
        Map<ArticleRef, Map<Integer, Hit>> byArticle = new LinkedHashMap<>();
        for (Hit hit : hits) {
            byArticle.computeIfAbsent(new ArticleRef(hit.norm(), hit.article()), k -> new LinkedHashMap<>())
                    .putIfAbsent(hit.position(), hit);
        }
        return byArticle.entrySet().stream()
                .map(entry -> toArticle(entry.getKey(), new ArrayList<>(entry.getValue().values())))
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
