package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Deterministic checks on a model answer (invariants 1 and 2). Never delegated to the prompt. */
public final class AnswerChecker {

    private AnswerChecker() {
    }

    /** The first rule the answer breaks, or empty when it may be shown. */
    public static Optional<String> violation(ModelAnswer answer, List<Article> givenArticles) {
        if (answer.citedArticles().isEmpty()) {
            return Optional.of("the answer cites no article");
        }
        Set<ArticleRef> given = givenArticles.stream().map(Article::ref).collect(Collectors.toSet());
        return answer.citedArticles().stream()
                .filter(cited -> !given.contains(cited))
                .findFirst()
                .map(cited -> "cited an article that was not provided: " + cited);
    }
}
