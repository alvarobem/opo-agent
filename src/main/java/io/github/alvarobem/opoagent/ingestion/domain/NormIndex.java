package io.github.alvarobem.opoagent.ingestion.domain;

import java.time.LocalDate;
import java.util.List;

/** The blocks of a norm, in source order. */
public record NormIndex(String normId, List<Entry> entries) {

    public NormIndex {
        if (normId == null || normId.isBlank()) {
            throw new IllegalArgumentException("An index needs a norm id");
        }
        entries = List.copyOf(entries);
    }

    /** {@code title} is empty for blocks the BOE leaves untitled. */
    public record Entry(String blockId, String title, LocalDate updatedOn) {

        public Entry {
            if (blockId == null || blockId.isBlank()) {
                throw new IllegalArgumentException("An index entry needs a block id");
            }
        }
    }
}
