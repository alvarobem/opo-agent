package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArticleIdTests {

    @Test
    void stripsBothParts() {
        var id = new ArticleId("  Ley 39/2015 ", " 30 bis\n");

        assertThat(id.norm()).isEqualTo("Ley 39/2015");
        assertThat(id.article()).isEqualTo("30 bis");
    }

    @Test
    void theNormIsRequired() {
        assertThatThrownBy(() -> new ArticleId(" ", "122")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("norm must not be blank");
        assertThatThrownBy(() -> new ArticleId(null, "122")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theArticleIsRequired() {
        assertThatThrownBy(() -> new ArticleId("Ley 39/2015", "")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("article must not be blank");
        assertThatThrownBy(() -> new ArticleId("Ley 39/2015", null)).isInstanceOf(IllegalArgumentException.class);
    }
}
