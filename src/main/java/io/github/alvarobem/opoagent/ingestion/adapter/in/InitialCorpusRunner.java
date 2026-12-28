package io.github.alvarobem.opoagent.ingestion.adapter.in;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.in.IngestNormUseCase;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.result.IngestNormResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

/**
 * Ingests the initial corpus (the norms in {@code opo.ingestion.initial-norms}) when started with
 * {@code --opo.ingestion.initial-corpus=true}, one virtual thread per norm. Safe to repeat and to rerun after a
 * crash: finished blocks are skipped. A norm the BOE cannot serve is reported and the others still finish; the
 * process then exits with an error.
 */
@Component
@ConditionalOnProperty(name = "opo.ingestion.initial-corpus", havingValue = "true")
@RequiredArgsConstructor
class InitialCorpusRunner implements ApplicationRunner {

    private final IngestNormUseCase ingestNorm;

    @Value("#{'${opo.ingestion.initial-norms}'.split('\\s*,\\s*')}")
    private final List<String> normIds;

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        var failed = new ArrayList<String>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var runs = normIds.stream()
                    .map(id -> executor.submit(() -> ingestNorm.ingest(new IngestNormCommand(id))))
                    .toList();
            for (int i = 0; i < runs.size(); i++) {
                try {
                    print(runs.get(i).get());
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof BoeAccessException access)) {
                        throw new IllegalStateException("Unexpected failure ingesting " + normIds.get(i), e.getCause());
                    }
                    System.err.printf("%s: NOT ingested, %s%n", normIds.get(i), access.getMessage());
                    failed.add(normIds.get(i));
                }
            }
        }
        if (!failed.isEmpty()) {
            throw new IllegalStateException(failed.size() + " of " + normIds.size()
                    + " norms were not ingested (" + String.join(", ", failed) + "); run again to resume");
        }
    }

    private static void print(IngestNormResult norm) {
        System.out.printf("%s (%s): %d blocks stored, %d unchanged, %d versions not yet in force. BOE updated it at %s%n",
                norm.normId(), norm.title(), norm.blocksStored(), norm.blocksUnchanged(), norm.pendingVersions(),
                norm.updatedAt());
    }
}
