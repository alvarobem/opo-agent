package io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto;

import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;

import java.util.List;

/** A norm index as the BOE sends it. */
public record NormIndexDto(String normId, List<EntryDto> entries) {

    public NormIndex toDomain() {
        return new NormIndex(normId, entries.stream().map(EntryDto::toDomain).toList());
    }

    public record EntryDto(String blockId, String title, String updatedOn) {

        public NormIndex.Entry toDomain() {
            return new NormIndex.Entry(blockId, title, BoeDates.day(updatedOn));
        }
    }
}
