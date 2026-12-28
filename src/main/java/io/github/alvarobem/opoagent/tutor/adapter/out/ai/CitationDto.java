package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;

record CitationDto(
        @JsonPropertyDescription("The norm text, as the model wrote it. Required.")
        String norm,
        @JsonPropertyDescription("The article number the model cited. Required.")
        String article
) {

    ArticleRef toDomain() {
        return new ArticleRef(norm, article);
    }
}
