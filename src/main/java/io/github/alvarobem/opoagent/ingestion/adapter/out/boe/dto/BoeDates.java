package io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Date formats of the BOE, one per source: versions and index use {@code AAAAMMDD}, metadata updates {@code AAAAMMDDTHHmmSSZ}. */
final class BoeDates {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter UPDATE_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private BoeDates() {
    }

    static LocalDate day(String value) {
        return LocalDate.parse(value, DAY);
    }

    static Instant updateStamp(String value) {
        return Instant.from(UPDATE_STAMP.parse(value));
    }
}
