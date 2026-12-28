package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.domain.FinishReason;
import io.github.alvarobem.opoagent.tutor.application.result.SayHelloResult;
import io.github.alvarobem.opoagent.tutor.domain.ModelReply;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SayHelloServiceTests {

    @Test
    void sendsHelloAndReportsTheReplyWithTheMeasuredLatency() {
        SteppingClock clock = new SteppingClock(Duration.ofMillis(250));
        List<String> prompts = new ArrayList<>();
        ModelReply reply = new ModelReply("Hola, ¿qué tal?", FinishReason.Known.END_TURN, 8, 12);
        SayHelloService service = new SayHelloService(prompt -> {
            prompts.add(prompt);
            return reply;
        }, clock);

        SayHelloResult result = service.sayHello();

        assertThat(prompts).containsExactly("hola");
        assertThat(result.reply()).isEqualTo("Hola, ¿qué tal?");
        assertThat(result.finishReason()).isEqualTo("END_TURN");
        assertThat(result.inputTokens()).isEqualTo(8);
        assertThat(result.outputTokens()).isEqualTo(12);
        assertThat(result.latency()).isEqualTo(Duration.ofMillis(250));
    }

    /** Every reading of the clock advances time by a fixed step. */
    private static final class SteppingClock extends Clock {
        private final Duration step;
        private Instant now = Instant.parse("2026-12-23T10:00:00Z");
        private boolean first = true;

        SteppingClock(Duration step) {
            this.step = step;
        }

        @Override
        public Instant instant() {
            if (!first) {
                now = now.plus(step);
            }
            first = false;
            return now;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
