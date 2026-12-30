package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** An answer that passed the checks: every citation is one of the articles the model was given. */
public record CitedAnswer(String text, List<ArticleSource> citations) {

    public CitedAnswer {
        citations = List.copyOf(citations);
    }

    /**
     * Resolves what the model cited against the corpus. Call it only after {@link ModelAnswer#violation}
     * found nothing. An article given in several fragments is resolved from the first one.
     *
     * @throws IllegalArgumentException if a cited article is not in {@code givenArticles}
     */
    public static CitedAnswer from(ModelAnswer answer, List<Article> givenArticles) {
        Map<ArticleRef, Article> byRef = givenArticles.stream()
                .collect(Collectors.toMap(Article::ref, Function.identity(), (first, other) -> first));
        List<ArticleSource> citations = answer.citedArticles().stream()
                .distinct()
                .map(ref -> requireProvided(byRef, ref).source())
                .toList();
        return new CitedAnswer(answer.text(), citations);
    }

    private static Article requireProvided(Map<ArticleRef, Article> byRef, ArticleRef ref) {
        Article article = byRef.get(ref);
        if (article == null) {
            throw new IllegalArgumentException("not a provided article: " + ref);
        }
        return article;
    }
}
