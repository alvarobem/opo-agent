package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ToolErrorTests {

    @Test
    void theModelMayTryAgainAfterEverythingExceptAnInternalError() {
        assertThat(ErrorCategory.UNAVAILABLE.isRetryable()).isTrue();
        // The model can fix the argument and call again.
        assertThat(ErrorCategory.MALFORMED_INPUT.isRetryable()).isTrue();
        assertThat(ErrorCategory.INTERNAL_ERROR.isRetryable()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(ErrorCategory.class)
    void everyErrorSaysItIsAnErrorAndCarriesItsCategoryAdviceAndRetryability(ErrorCategory category) {
        ToolError error = ToolError.of(category, "The lookup failed.");

        assertThat(error.isError()).isTrue();
        assertThat(error.errorCategory()).isEqualTo(category);
        assertThat(error.isRetryable()).isEqualTo(category.isRetryable());
        assertThat(error.suggestion()).isNotBlank();
        assertThat(error.message()).isEqualTo("The lookup failed.");
    }
}
