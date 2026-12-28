package io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto;

import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;

import java.util.Optional;

/** Norm metadata as the BOE sends it. {@code inForceFrom} is null when absent; the statuses are "S"/"N" flags. */
public record NormMetadataDto(
        String id,
        String title,
        String rank,
        String publicationDate,
        String inForceFrom,
        String updatedAt,
        String repealedStatus,
        String annulledStatus,
        String consolidatedHtmlUrl) {

    public NormMetadata toDomain() {
        return new NormMetadata(id, title, rank, BoeDates.day(publicationDate),
                Optional.ofNullable(inForceFrom).map(BoeDates::day), BoeDates.updateStamp(updatedAt),
                "S".equals(repealedStatus), "S".equals(annulledStatus), consolidatedHtmlUrl);
    }
}
