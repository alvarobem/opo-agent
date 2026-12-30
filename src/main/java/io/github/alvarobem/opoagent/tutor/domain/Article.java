package io.github.alvarobem.opoagent.tutor.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One article as loaded from the corpus: its provenance and its text.
 *
 * @param source where the text comes from
 * @param text   the text of the article, or the part of it that was retrieved
 */
public record Article(ArticleSource source, String text) {

    /** Placed between two fragments of the same article when the text between them was not retrieved. */
    static final String OMISSION = "[…]";

    public Article {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(text, "text");
    }

    public ArticleRef ref() {
        return source.ref();
    }

    /**
     * Turns the fragments the tools returned during a research run into the articles the answer is checked against.
     * The fragments of one article version (same {@link ArticleSource}) are assembled into a single {@link Article}, so each article is checked once and
     * not as several unrelated pieces. Two versions of one article never merge into one text.
     *
     * <ul>
     *   <li>Articles keep the order in which their first fragment arrived.</li>
     *   <li>Inside an article the fragments go by {@code position}, not by relevance.</li>
     *   <li>The same fragment returned twice (two searches) counts once.</li>
     *   <li>Consecutive positions are joined with a line break; if some position is missing between two fragments,
     *       {@link #OMISSION} goes on its own line between them.</li>
     * </ul>
     */
    public static List<Article> assemble(List<ArticleFragment> fragments) {
        Map<ArticleSource, Map<Integer, ArticleFragment>> byArticle = new LinkedHashMap<>();
        for (ArticleFragment fragment : fragments) {
            byArticle.computeIfAbsent(fragment.source(), k -> new LinkedHashMap<>())
                    .putIfAbsent(fragment.position(), fragment);
        }
        return byArticle.values().stream()
                .map(entry -> assembleOne(new ArrayList<>(entry.values())))
                .toList();
    }

    private static Article assembleOne(List<ArticleFragment> fragments) {
        List<ArticleFragment> ordered = fragments.stream()
                .sorted(Comparator.comparingInt(ArticleFragment::position)).toList();
        StringBuilder text = new StringBuilder(ordered.getFirst().text());
        for (int i = 1; i < ordered.size(); i++) {
            boolean consecutive = ordered.get(i).position() == ordered.get(i - 1).position() + 1;
            text.append(consecutive ? "\n" : "\n" + OMISSION + "\n").append(ordered.get(i).text());
        }
        return new Article(ordered.getFirst().source(), text.toString());
    }
}
