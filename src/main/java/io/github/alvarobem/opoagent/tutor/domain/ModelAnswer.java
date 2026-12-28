package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What the model claimed, before any check. Untrusted: the only way to turn it into something the user
 * may see is {@link #decide}. The checks are deterministic and live here, never in the prompt
 * (invariants 1 and 2).
 */
public record ModelAnswer(String text, List<ArticleRef> citedArticles) {

    public ModelAnswer {
        Objects.requireNonNull(text, "text");
        citedArticles = List.copyOf(citedArticles);
    }

    /**
     * Turns this claim into the outcome the user may see. This is the abstention rule (invariant 2).
     *
     * <p>Decide which situations give {@link AnswerOutcome.Cited}, {@link AnswerOutcome.Abstained} and
     * {@link AnswerOutcome.Rejected}. {@link #violation} and {@link CitedAnswer#from} are available.
     */
    public AnswerOutcome decide(List<Article> givenArticles) {
        if (citedArticles.isEmpty()) {
            return new AnswerOutcome.Abstained();
        }
        Optional<String> violation = this.violation(givenArticles);
        if (violation.isPresent()) {
            return new AnswerOutcome.Rejected(violation.get());
        }
        CitedAnswer citedAnswer = CitedAnswer.from(this, givenArticles);
        return new AnswerOutcome.Cited(citedAnswer);
    }

    /** The first rule this answer breaks against the articles the model was given, or empty. */
    private Optional<String> violation(List<Article> givenArticles) {
        Set<ArticleRef> given = givenArticles.stream().map(Article::ref).collect(Collectors.toSet());
        return citedArticles.stream()
                .filter(cited -> !given.contains(cited))
                .findFirst()
                .map(cited -> "cited an article that was not provided: " + cited);
    }
}
