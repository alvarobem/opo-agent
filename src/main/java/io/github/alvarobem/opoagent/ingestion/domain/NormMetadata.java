package io.github.alvarobem.opoagent.ingestion.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** What the BOE says about a norm as a whole. {@code updatedAt} must be shown to the user (BOE terms). */
public record NormMetadata(
        String id,
        String title,
        String rank,
        LocalDate publicationDate,
        Optional<LocalDate> inForceFrom,
        Instant updatedAt,
        boolean repealed,
        boolean annulled,
        String consolidatedHtmlUrl) {

    public NormMetadata {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A norm needs an id");
        }
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(publicationDate, "publicationDate");
        Objects.requireNonNull(inForceFrom, "inForceFrom");
        Objects.requireNonNull(updatedAt, "updatedAt");
        Objects.requireNonNull(consolidatedHtmlUrl, "consolidatedHtmlUrl");
    }
}
