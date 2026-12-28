package io.github.alvarobem.opoagent.tutor.application.service;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.application.port.in.SayHelloUseCase;
import io.github.alvarobem.opoagent.tutor.application.port.out.ModelCallPort;
import io.github.alvarobem.opoagent.tutor.domain.HelloReport;
import io.github.alvarobem.opoagent.tutor.domain.ModelReply;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
class SayHelloService implements SayHelloUseCase {

    static final String PROMPT = "hola";

    private final ModelCallPort model;
    private final Clock clock;

    @Override
    public HelloReport sayHello() {
        Instant start = clock.instant();
        ModelReply reply = model.ask(PROMPT);
        return new HelloReport(reply, Duration.between(start, clock.instant()));
    }
}
