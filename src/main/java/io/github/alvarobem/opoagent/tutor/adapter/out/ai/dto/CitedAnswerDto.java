package io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;

import java.util.List;
import java.util.Objects;

/**
 * Structured output of the model (untrusted). Mapped to the domain {@link ModelAnswer}.
 *
 * <p>Agreed design (P1-01): the model writes only the answer text and the articles it used; date and
 * BOE come from the corpus, never from the model. The citation list may be empty (nothing supports an
 * answer) instead of the model inventing one.
 *
 * <p>JSON the test expects:
 * {@code {"answer": "...", "citations": [{"norm": "Ley 39/2015", "article": "21"}]}}
 */
public record CitedAnswerDto(
        @JsonPropertyDescription("The answer text, as the model wrote it. Required.")
        String answer,
        @JsonPropertyDescription("The list of articles the model cited, each with norm + article. May be empty.")
        List<CitationDto> citations
) {
    public ModelAnswer toDomain() {
        List<ArticleRef> articleRefs = List.of();
        if (Objects.nonNull(citations)) {
            articleRefs = citations.stream().map(CitationDto::toDomain).toList();
        }
        return new ModelAnswer(answer, articleRefs);
    }
}
