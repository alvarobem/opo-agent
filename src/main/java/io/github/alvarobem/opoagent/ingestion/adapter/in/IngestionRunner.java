package io.github.alvarobem.opoagent.ingestion.adapter.in;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.in.IngestNormUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Ingests the norm named by {@code opo.ingestion.norm} (for example {@code --opo.ingestion.norm=BOE-A-1978-31229}). */
@Component
@ConditionalOnProperty(name = "opo.ingestion.norm")
@RequiredArgsConstructor
class IngestionRunner implements ApplicationRunner {

    private final IngestNormUseCase ingestNorm;

    @Value("${opo.ingestion.norm}")
    private final String normId;

    @Override
    public void run(ApplicationArguments args) {
        var result = ingestNorm.ingest(new IngestNormCommand(normId));
        System.out.printf("%s (%s): %d blocks stored, %d unchanged, %d versions not yet in force. BOE updated it at %s%n",
                result.normId(), result.title(), result.blocksStored(), result.blocksUnchanged(),
                result.pendingVersions(), result.updatedAt());
    }
}
