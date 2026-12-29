package io.github.alvarobem.opoagent.tutor.domain;

import java.util.List;
import java.util.Objects;

/**
 * What a research run returned: the model's claim and the articles it was given along the way (everything its tools
 * returned). The claim is checked against {@code consulted}, never against what the model says it read.
 */
public record ResearchedAnswer(ModelAnswer answer, List<Article> consulted) {

    public ResearchedAnswer {
        Objects.requireNonNull(answer, "answer");
        consulted = List.copyOf(consulted);
    }
}
