package io.github.alvarobem.opoagent.tutor.adapter.in;

import io.github.alvarobem.opoagent.tutor.application.port.in.SayHolaUseCase;
import io.github.alvarobem.opoagent.tutor.domain.HolaReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Startup smoke call (roadmap Q5): the reply and its metadata are read in the app log. */
@Component
@ConditionalOnProperty(name = "opo.smoke.hola.enabled", havingValue = "true")
class HolaSmokeRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HolaSmokeRunner.class);

    private final SayHolaUseCase sayHola;

    HolaSmokeRunner(SayHolaUseCase sayHola) {
        this.sayHola = sayHola;
    }

    @Override
    public void run(ApplicationArguments args) {
        HolaReport report = sayHola.sayHola();
        log.info("hola reply='{}' finishReason={} inputTokens={} outputTokens={} latencyMs={}",
                report.reply().text(), report.reply().finishReason(), report.reply().inputTokens(),
                report.reply().outputTokens(), report.latency().toMillis());
    }
}
