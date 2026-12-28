package io.github.alvarobem.opoagent.tutor.domain;

import java.time.Duration;
import java.util.Objects;

/** The model reply to the smoke call, with the latency measured around it. */
public record HelloReport(ModelReply reply, Duration latency) {

    public HelloReport {
        Objects.requireNonNull(reply, "reply");
        Objects.requireNonNull(latency, "latency");
    }
}
