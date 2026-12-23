package io.github.alvarobem.opoagent.tutor.domain;

import java.time.Duration;
import java.util.Objects;

/** The model reply to the smoke call, with the latency measured around it. */
public record HolaReport(ModelReply reply, Duration latency) {

    public HolaReport {
        Objects.requireNonNull(reply, "reply");
        Objects.requireNonNull(latency, "latency");
    }
}
