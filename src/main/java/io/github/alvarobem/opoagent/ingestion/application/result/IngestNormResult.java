package io.github.alvarobem.opoagent.ingestion.application.result;

import java.time.Instant;

/**
 * What an ingestion run did. {@code updatedAt} is the BOE's last update of the norm (to be shown to the user);
 * {@code pendingVersions} counts stored versions published but not yet in force on the run date.
 */
public record IngestNormResult(
        String normId,
        String title,
        Instant updatedAt,
        int blocksStored,
        int blocksUnchanged,
        int pendingVersions) {
}
