package io.github.alvarobem.opoagent.ingestion.application.result;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** The ingested corpus as other modules see it: blocks with every version of their text. */
public record ListCorpusBlocksResult(List<BlockResult> blocks) {

    public ListCorpusBlocksResult {
        blocks = List.copyOf(blocks);
    }

    /** {@code type} is the BOE block type (for example {@code precepto}). */
    public record BlockResult(String normId, String normTitle, String blockId, String type, String title,
                              List<VersionResult> versions) {

        public BlockResult {
            versions = List.copyOf(versions);
        }
    }

    /**
     * {@code inForceFrom} and {@code inForceUntil} are empty when the BOE does not say; {@code inForceUntil} is
     * exclusive. {@code amendingNormId} is the BOE document this version was published in.
     */
    public record VersionResult(String text, LocalDate publicationDate, Optional<LocalDate> inForceFrom,
                                Optional<LocalDate> inForceUntil, String amendingNormId, String contentHash) {
    }
}
