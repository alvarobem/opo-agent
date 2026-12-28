package io.github.alvarobem.opoagent.ingestion.adapter.in;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.in.IngestNormUseCase;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.result.IngestNormResult;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InitialCorpusRunnerTests {

    private static final List<String> attempted = Collections.synchronizedList(new java.util.ArrayList<>());
    private static Function<String, IngestNormResult> behaviour;

    @Configuration
    @Import(InitialCorpusRunner.class)
    static class Config {
        @Bean
        IngestNormUseCase useCase() {
            return (IngestNormCommand command) -> {
                attempted.add(command.normId());
                return behaviour.apply(command.normId());
            };
        }
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class)
            .withPropertyValues("opo.ingestion.initial-norms=N1, N2 ,N3");

    private static IngestNormResult done(String normId) {
        return new IngestNormResult(normId, "t", Instant.EPOCH, 1, 0, 0);
    }

    @Test
    void doesNothingUnlessTheFlagIsSet() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(InitialCorpusRunner.class));
    }

    @Test
    void ingestsEveryConfiguredNorm() {
        attempted.clear();
        behaviour = InitialCorpusRunnerTests::done;

        contextRunner.withPropertyValues("opo.ingestion.initial-corpus=true").run(context -> {
            context.getBean(InitialCorpusRunner.class).run(new DefaultApplicationArguments());

            assertThat(attempted).containsExactlyInAnyOrder("N1", "N2", "N3");
        });
    }

    @Test
    void ingestsTheNormsConcurrently() {
        attempted.clear();
        var allInFlight = new CountDownLatch(3);
        behaviour = normId -> {
            allInFlight.countDown();
            try {
                if (!allInFlight.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("The norms did not run at the same time");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return done(normId);
        };

        contextRunner.withPropertyValues("opo.ingestion.initial-corpus=true").run(context ->
                context.getBean(InitialCorpusRunner.class).run(new DefaultApplicationArguments()));

        assertThat(allInFlight.getCount()).isZero();
    }

    @Test
    void aNormTheBoeCannotServeFailsTheRunButTheOthersFinish() {
        attempted.clear();
        behaviour = normId -> {
            if (normId.equals("N2")) {
                throw new BoeAccessException(Kind.UNAVAILABLE, "down");
            }
            return done(normId);
        };

        contextRunner.withPropertyValues("opo.ingestion.initial-corpus=true").run(context -> {
            assertThatThrownBy(() -> context.getBean(InitialCorpusRunner.class)
                    .run(new DefaultApplicationArguments()))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("1 of 3").hasMessageContaining("N2");

            assertThat(attempted).containsExactlyInAnyOrder("N1", "N2", "N3");
        });
    }

    @Test
    void aFailureThatIsNotABoeAccessErrorIsNotSwallowed() {
        attempted.clear();
        behaviour = normId -> {
            throw new IllegalArgumentException("bug");
        };

        contextRunner.withPropertyValues("opo.ingestion.initial-corpus=true").run(context ->
                assertThatThrownBy(() -> context.getBean(InitialCorpusRunner.class)
                        .run(new DefaultApplicationArguments()))
                        .isInstanceOf(IllegalStateException.class).hasCauseInstanceOf(IllegalArgumentException.class));
    }
}
