package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.in.IngestNormUseCase;
import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.IngestionProgressPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.NormStorePort;
import io.github.alvarobem.opoagent.ingestion.application.result.IngestNormResult;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Fetches a norm and writes only the blocks that differ from what is stored. A block whose BOE index date is already
 * stored is finished and is not fetched again, which is what makes an interrupted run resumable. A BOE failure
 * propagates: nothing is closed or deleted because a read failed, and the blocks already written stay valid for the
 * next run. Stateless, so several norms can be ingested at once by calling it from several threads.
 */
@Service
@RequiredArgsConstructor
public class IngestNormService implements IngestNormUseCase {

    private final ConsolidatedLegislationPort boe;
    private final NormStorePort store;
    private final Clock clock;
    private final IngestionProgressPort progress;

    @Override
    public IngestNormResult ingest(IngestNormCommand command) {
        var today = LocalDate.now(clock);
        var metadata = boe.metadata(command.normId());
        var index = boe.index(command.normId());
        store.saveNorm(metadata);
        int total = index.entries().size();
        progress.normStarted(metadata.id(), metadata.title(), total);

        int stored = 0;
        int unchanged = 0;
        int pending = 0;
        int processed = 0;
        for (var entry : index.entries()) {
            var current = store.findBlock(command.normId(), entry.blockId());
            Block block;
            if (current.isPresent() && isFinished(command.normId(), entry)) {
                block = current.get();
                unchanged++;
            } else {
                block = boe.block(command.normId(), entry.blockId());
                if (current.isPresent() && current.get().covers(block)) {
                    unchanged++;
                } else {
                    stored++;
                }
                store.saveBlock(command.normId(), block, entry.updatedOn());
            }
            pending += (int) block.versions().stream().filter(version -> version.isPendingOn(today)).count();
            progress.blockProcessed(command.normId(), ++processed, total);
        }
        return new IngestNormResult(metadata.id(), metadata.title(), metadata.updatedAt(), stored, unchanged, pending);
    }

    /** A block is finished when it was stored for the very index date the BOE lists now: nothing to fetch. */
    private boolean isFinished(String normId, NormIndex.Entry entry) {
        return entry.updatedOn() != null
                && store.sourceUpdatedOn(normId, entry.blockId()).filter(entry.updatedOn()::equals).isPresent();
    }
}
