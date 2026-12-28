package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequestThrottleTests {

    private long now;
    private final List<Duration> sleeps = new ArrayList<>();
    private final RequestThrottle throttle = new RequestThrottle(Duration.ofMillis(300), () -> now, pause -> {
        sleeps.add(pause);
        now += pause.toNanos();
    });

    @Test
    void theFirstRequestDoesNotWait() {
        throttle.beforeRequest();

        assertThat(sleeps).isEmpty();
    }

    @Test
    void aRequestRightAfterAnotherWaitsTheWholeInterval() {
        throttle.beforeRequest();

        throttle.beforeRequest();

        assertThat(sleeps).containsExactly(Duration.ofMillis(300));
    }

    @Test
    void aRequestOnlyWaitsForWhatIsLeftOfTheInterval() {
        throttle.beforeRequest();
        now += Duration.ofMillis(100).toNanos();

        throttle.beforeRequest();

        assertThat(sleeps).containsExactly(Duration.ofMillis(200));
    }

    @Test
    void aRequestAfterTheIntervalDoesNotWait() {
        throttle.beforeRequest();
        now += Duration.ofMillis(300).toNanos();

        throttle.beforeRequest();

        assertThat(sleeps).isEmpty();
    }
}
