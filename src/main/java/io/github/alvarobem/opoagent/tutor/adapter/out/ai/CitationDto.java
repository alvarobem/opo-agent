package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;

record CitationDto(
        @JsonPropertyDescription("The norma text, as the model wrote it. Required.")
        String norma,
        @JsonPropertyDescription("The article number the model cited. Required.")
        String articulo
) {

    ArticleRef toDomain() {
        return new ArticleRef(norma, articulo);
    }
}
