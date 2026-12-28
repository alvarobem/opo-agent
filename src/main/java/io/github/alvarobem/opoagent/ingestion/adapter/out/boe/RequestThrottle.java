package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import java.time.Duration;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Keeps a minimum interval between consecutive requests to the BOE, which documents no rate limit. Callers share
 * one instance, so the pause holds across threads.
 */
class RequestThrottle {

    private final long intervalNanos;
    private final LongSupplier nanoClock;
    private final Consumer<Duration> sleeper;
    private long lastRequestAt;
    private boolean requested;

    RequestThrottle(Duration minInterval, LongSupplier nanoClock, Consumer<Duration> sleeper) {
        this.intervalNanos = minInterval.toNanos();
        this.nanoClock = nanoClock;
        this.sleeper = sleeper;
    }

    static RequestThrottle every(Duration minInterval) {
        return new RequestThrottle(minInterval, System::nanoTime, pause -> {
            try {
                Thread.sleep(pause);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting to call the BOE", e);
            }
        });
    }

    /** Blocks until the interval since the previous request has passed, then counts this request. */
    synchronized void beforeRequest() {
        if (requested) {
            long waitNanos = intervalNanos - (nanoClock.getAsLong() - lastRequestAt);
            if (waitNanos > 0) {
                sleeper.accept(Duration.ofNanos(waitNanos));
            }
        }
        requested = true;
        lastRequestAt = nanoClock.getAsLong();
    }
}
