package io.github.alvarobem.opoagent.rag.application.query;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchFragmentsQueryTests {

    @Test
    void theTextIsStripped() {
        assertThat(new SearchFragmentsQuery("  plazos por días \n", 5).text()).isEqualTo("plazos por días");
    }

    @Test
    void aBlankTextIsRejected() {
        assertThatThrownBy(() -> new SearchFragmentsQuery("   ", 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void topKMustBePositive() {
        assertThatThrownBy(() -> new SearchFragmentsQuery("plazos", 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
