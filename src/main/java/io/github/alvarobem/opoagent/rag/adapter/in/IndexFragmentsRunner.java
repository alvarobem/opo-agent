package io.github.alvarobem.opoagent.rag.adapter.in;

import io.github.alvarobem.opoagent.rag.application.command.IndexFragmentsCommand;
import io.github.alvarobem.opoagent.rag.application.port.in.IndexFragmentsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Indexes the ingested corpus when started with {@code --opo.rag.index=true}. Safe to repeat. */
@Component
@ConditionalOnProperty(name = "opo.rag.index", havingValue = "true")
@RequiredArgsConstructor
class IndexFragmentsRunner implements ApplicationRunner {

    private final IndexFragmentsUseCase indexFragments;

    @Value("${opo.rag.fragment-max-chars}")
    private final int maxChars;

    @Override
    public void run(ApplicationArguments args) {
        var result = indexFragments.index(new IndexFragmentsCommand(maxChars));
        System.out.printf("Indexed %d article versions into %d fragments (limit %d characters)%n",
                result.versions(), result.fragments(), maxChars);
    }
}
