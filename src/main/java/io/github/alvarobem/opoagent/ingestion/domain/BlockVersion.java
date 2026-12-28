package io.github.alvarobem.opoagent.ingestion.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

/**
 * One version of a block's text. {@code inForceFrom} and {@code inForceUntil} are absent when the source does not
 * say: an absent date is never guessed. {@code inForceUntil} is exclusive.
 */
public record BlockVersion(
        String text,
        LocalDate publicationDate,
        Optional<LocalDate> inForceFrom,
        Optional<LocalDate> inForceUntil,
        String amendingNormId,
        String contentHash) {

    public BlockVersion {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A version needs text");
        }
        Objects.requireNonNull(publicationDate, "publicationDate");
        Objects.requireNonNull(inForceFrom, "inForceFrom");
        Objects.requireNonNull(inForceUntil, "inForceUntil");
        if (amendingNormId == null || amendingNormId.isBlank()) {
            throw new IllegalArgumentException("A version needs the norm that introduced it");
        }
        if (contentHash == null || contentHash.isBlank()) {
            throw new IllegalArgumentException("A version needs a content hash");
        }
        if (inForceFrom.isPresent() && inForceUntil.isPresent() && !inForceUntil.get().isAfter(inForceFrom.get())) {
            throw new IllegalArgumentException("inForceUntil must be after inForceFrom");
        }
    }

    /** A version whose end is not known yet; the hash is computed from the text with whitespace runs collapsed. */
    public static BlockVersion of(String text, LocalDate publicationDate, Optional<LocalDate> inForceFrom,
                                   String amendingNormId) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A version needs text");
        }
        return new BlockVersion(text, publicationDate, inForceFrom, Optional.empty(), amendingNormId,
                hash(text));
    }

    /** Published but not yet in force on {@code date}: its start is known and later. An unknown start is not pending. */
    public boolean isPendingOn(LocalDate date) {
        return inForceFrom.isPresent() && inForceFrom.get().isAfter(date);
    }

    BlockVersion endingAt(LocalDate end) {
        return new BlockVersion(text, publicationDate, inForceFrom, Optional.of(end), amendingNormId,
                contentHash);
    }

    private static String hash(String text) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var normalized = text.strip().replaceAll("\\s+", " ");
            return HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is guaranteed by every JDK", e);
        }
    }
}
