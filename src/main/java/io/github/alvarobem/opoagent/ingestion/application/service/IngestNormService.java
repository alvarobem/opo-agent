package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.in.IngestNormUseCase;
import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.NormStorePort;
import io.github.alvarobem.opoagent.ingestion.application.result.IngestNormResult;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Fetches a norm and writes only the blocks that differ from what is stored. A BOE failure propagates: nothing is
 * closed or deleted because a read failed, and the blocks already written stay valid for the next run.
 */
@Service
@RequiredArgsConstructor
public class IngestNormService implements IngestNormUseCase {

    private final ConsolidatedLegislationPort boe;
    private final NormStorePort store;
    private final Clock clock;

    @Override
    public IngestNormResult ingest(IngestNormCommand command) {
        var today = LocalDate.now(clock);
        var metadata = boe.metadata(command.normId());
        var index = boe.index(command.normId());
        store.saveNorm(metadata);

        int stored = 0;
        int unchanged = 0;
        int pending = 0;
        for (var entry : index.entries()) {
            Block fetched = boe.block(command.normId(), entry.blockId());
            var current = store.findBlock(command.normId(), entry.blockId());
            if (current.isPresent() && current.get().covers(fetched)) {
                unchanged++;
            } else {
                store.saveBlock(command.normId(), fetched);
                stored++;
            }
            pending += (int) fetched.versions().stream().filter(version -> version.isPendingOn(today)).count();
        }
        return new IngestNormResult(metadata.id(), metadata.title(), metadata.updatedAt(), stored, unchanged, pending);
    }
}
