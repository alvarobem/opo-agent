package io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;

public record CitationDto(
        @JsonPropertyDescription("The norm text, as the model wrote it. Required.")
        String norm,
        @JsonPropertyDescription("The article number the model cited. Required.")
        String article
) {

    public ArticleRef toDomain() {
        return new ArticleRef(norm, article);
    }
}
