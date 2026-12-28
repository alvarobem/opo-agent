package io.github.alvarobem.opoagent.tutor.application.result;

import java.time.Duration;

/** The model's reply to the smoke call and its metadata. */
public record SayHelloResult(String reply, String finishReason, Integer inputTokens, Integer outputTokens,
                             Duration latency) {
}
