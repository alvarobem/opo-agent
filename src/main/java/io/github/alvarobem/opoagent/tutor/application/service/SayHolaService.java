package io.github.alvarobem.opoagent.tutor.application.service;

import io.github.alvarobem.opoagent.tutor.application.port.in.SayHolaUseCase;
import io.github.alvarobem.opoagent.tutor.application.port.out.ModelCallPort;
import io.github.alvarobem.opoagent.tutor.domain.HolaReport;
import io.github.alvarobem.opoagent.tutor.domain.ModelReply;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
class SayHolaService implements SayHolaUseCase {

    static final String PROMPT = "hola";

    private final ModelCallPort model;
    private final Clock clock;

    SayHolaService(ModelCallPort model, Clock clock) {
        this.model = model;
        this.clock = clock;
    }

    @Override
    public HolaReport sayHola() {
        Instant start = clock.instant();
        ModelReply reply = model.ask(PROMPT);
        return new HolaReport(reply, Duration.between(start, clock.instant()));
    }
}
