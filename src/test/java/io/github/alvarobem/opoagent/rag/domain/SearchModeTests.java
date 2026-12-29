package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchModeTests {

    @Test
    void theConfiguredNameIsReadIgnoringCaseAndSpaces() {
        assertThat(SearchMode.parse("fulltext")).isEqualTo(SearchMode.FULLTEXT);
        assertThat(SearchMode.parse(" Vector ")).isEqualTo(SearchMode.VECTOR);
        assertThat(SearchMode.parse("HYBRID")).isEqualTo(SearchMode.HYBRID);
    }

    @Test
    void anUnknownNameFailsAndSaysWhichOnesExist() {
        assertThatThrownBy(() -> SearchMode.parse("semantic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fulltext, vector or hybrid");
    }
}
