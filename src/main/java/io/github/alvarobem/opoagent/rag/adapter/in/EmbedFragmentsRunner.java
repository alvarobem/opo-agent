package io.github.alvarobem.opoagent.rag.adapter.in;

import io.github.alvarobem.opoagent.rag.application.command.EmbedFragmentsCommand;
import io.github.alvarobem.opoagent.rag.application.port.in.EmbedFragmentsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Embeds the indexed fragments that have no embedding when started with {@code --opo.rag.embed=true}. Safe to repeat. */
@Component
@ConditionalOnProperty(name = "opo.rag.embed", havingValue = "true")
@RequiredArgsConstructor
class EmbedFragmentsRunner implements ApplicationRunner {

    private final EmbedFragmentsUseCase embedFragments;

    @Value("${opo.rag.embedding.batch-size}")
    private final int batchSize;

    @Override
    public void run(ApplicationArguments args) {
        var result = embedFragments.embed(new EmbedFragmentsCommand(batchSize));
        System.out.printf("Embedded %d fragments (batches of %d)%n", result.fragments(), batchSize);
    }
}
