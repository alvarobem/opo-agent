package io.github.alvarobem.opoagent.tutor.adapter.in;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.application.port.in.SayHelloUseCase;
import io.github.alvarobem.opoagent.tutor.domain.HelloReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Startup smoke call (roadmap Q5): the reply and its metadata are read in the app log. */
@Component
@ConditionalOnProperty(name = "opo.smoke.hello.enabled", havingValue = "true")
@RequiredArgsConstructor
class HelloSmokeRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HelloSmokeRunner.class);

    private final SayHelloUseCase sayHello;

    @Override
    public void run(ApplicationArguments args) {
        HelloReport report = sayHello.sayHello();
        log.info("hello reply='{}' finishReason={} inputTokens={} outputTokens={} latencyMs={}",
                report.reply().text(), report.reply().finishReason(), report.reply().inputTokens(),
                report.reply().outputTokens(), report.latency().toMillis());
    }
}
