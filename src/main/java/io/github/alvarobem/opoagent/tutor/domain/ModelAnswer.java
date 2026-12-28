package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;
import java.util.Objects;

/** What the model said, before any check. Untrusted: never show it without {@link AnswerChecker}. */
public record ModelAnswer(String text, List<ArticleRef> citedArticles) {

    public ModelAnswer {
        Objects.requireNonNull(text, "text");
        citedArticles = List.copyOf(citedArticles);
    }
}
