package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity;

import io.github.alvarobem.opoagent.ingestion.domain.BlockVersion;

import java.time.LocalDate;
import java.util.Optional;

/** A {@code block_version} row. {@code inForceFrom} and {@code inForceUntil} are null when the source says nothing. */
public record BlockVersionEntity(
        String text,
        LocalDate publicationDate,
        LocalDate inForceFrom,
        LocalDate inForceUntil,
        String amendingNormId,
        String contentHash) {

    public static BlockVersionEntity from(BlockVersion version) {
        return new BlockVersionEntity(version.text(), version.publicationDate(),
                version.inForceFrom().orElse(null), version.inForceUntil().orElse(null),
                version.amendingNormId(), version.contentHash());
    }

    /** Rebuilds the version through its constructor, so a corrupt row fails loudly instead of leaking. */
    public BlockVersion toDomain() {
        return new BlockVersion(text, publicationDate, Optional.ofNullable(inForceFrom),
                Optional.ofNullable(inForceUntil), amendingNormId, contentHash);
    }
}
