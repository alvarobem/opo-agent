package io.github.alvarobem.opoagent.rag.application.query;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LookupArticleQueryTests {

    @Test
    void keepsTheStrippedText() {
        assertThat(new LookupArticleQuery("  art. 1 CE ").text()).isEqualTo("art. 1 CE");
    }

    @Test
    void rejectsMissingOrBlankText() {
        assertThatThrownBy(() -> new LookupArticleQuery(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LookupArticleQuery("  ")).isInstanceOf(IllegalArgumentException.class);
    }
}
