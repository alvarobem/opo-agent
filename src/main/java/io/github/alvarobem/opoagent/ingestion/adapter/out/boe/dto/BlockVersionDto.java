package io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto;

import io.github.alvarobem.opoagent.ingestion.domain.BlockVersion;

import java.util.Optional;

/** A block version as the BOE sends it: raw strings, nothing validated. {@code inForceFrom} is null when absent. */
public record BlockVersionDto(String text, String publicationDate, String inForceFrom, String amendingNormId) {

    public BlockVersion toDomain() {
        return BlockVersion.of(text, BoeDates.day(publicationDate),
                Optional.ofNullable(inForceFrom).map(BoeDates::day), amendingNormId);
    }
}
