package io.github.alvarobem.opoagent.tutor.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FinishReasonTests {

    @Test
    void buildsAKnownReasonFromItsProviderValue() {
        assertThat(FinishReason.from("end_turn")).isEqualTo(FinishReason.Known.END_TURN);
        assertThat(FinishReason.from("MAX_TOKENS")).isEqualTo(FinishReason.Known.MAX_TOKENS);
    }

    @Test
    void keepsTheRawValueWhenItIsNotKnown() {
        assertThat(FinishReason.from("something_new")).isEqualTo(new FinishReason.Unknown("something_new"));
    }

    @Test
    void keepsNullWhenTheProviderReportsNone() {
        assertThat(FinishReason.from(null)).isEqualTo(new FinishReason.Unknown(null));
    }

    @Test
    void theLoopFinishesOnEndTurnAndRunsToolsOnToolUse() {
        assertThat(FinishReason.Known.END_TURN.loopDecision()).isEqualTo(LoopDecision.FINISH);
        assertThat(FinishReason.Known.TOOL_USE.loopDecision()).isEqualTo(LoopDecision.RUN_TOOLS);
    }

    @Test
    void theLoopFailsOnAnyOtherReasonIncludingOnesItDoesNotKnow() {
        assertThat(FinishReason.Known.MAX_TOKENS.loopDecision()).isEqualTo(LoopDecision.FAIL);
        assertThat(FinishReason.Known.REFUSAL.loopDecision()).isEqualTo(LoopDecision.FAIL);
        assertThat(new FinishReason.Unknown("something_new").loopDecision()).isEqualTo(LoopDecision.FAIL);
        assertThat(new FinishReason.Unknown(null).loopDecision()).isEqualTo(LoopDecision.FAIL);
    }
}
