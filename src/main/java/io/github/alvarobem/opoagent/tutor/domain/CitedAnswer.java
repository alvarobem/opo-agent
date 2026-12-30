package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;

/** An answer that passed the checks: every citation is one of the articles the model was given. */
public record CitedAnswer(String text, List<ArticleSource> citations) {

    public CitedAnswer {
        citations = List.copyOf(citations);
    }

    /**
     * Resolves what the model cited against the corpus. Each cited article is cited with every distinct source
     * (version) among the given articles, in order of first appearance. Call it only after
     * {@link ModelAnswer#violation} found nothing.
     *
     * @throws IllegalArgumentException if a cited article is not in {@code givenArticles}
     */
    public static CitedAnswer from(ModelAnswer answer, List<Article> givenArticles) {
        List<ArticleSource> citations = answer.citedArticles().stream()
                .distinct()
                .flatMap(ref -> sourcesOf(ref, givenArticles).stream())
                .toList();
        return new CitedAnswer(answer.text(), citations);
    }

    private static List<ArticleSource> sourcesOf(ArticleRef ref, List<Article> givenArticles) {
        List<ArticleSource> sources = givenArticles.stream()
                .filter(article -> article.ref().equals(ref))
                .map(Article::source)
                .distinct()
                .toList();
        if (sources.isEmpty()) {
            throw new IllegalArgumentException("not a provided article: " + ref);
        }
        return sources;
    }
}
