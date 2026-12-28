package io.github.alvarobem.opoagent.ingestion.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

/**
 * One version of a block's text. {@code vigenteDesde} and {@code vigenteHasta} are absent when the source does not
 * say: an absent date is never guessed. {@code vigenteHasta} is exclusive.
 */
public record VersionBloque(
        String texto,
        LocalDate fechaPublicacion,
        Optional<LocalDate> vigenteDesde,
        Optional<LocalDate> vigenteHasta,
        String normaModificadora,
        String contentHash) {

    public VersionBloque {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("A version needs text");
        }
        Objects.requireNonNull(fechaPublicacion, "fechaPublicacion");
        Objects.requireNonNull(vigenteDesde, "vigenteDesde");
        Objects.requireNonNull(vigenteHasta, "vigenteHasta");
        if (normaModificadora == null || normaModificadora.isBlank()) {
            throw new IllegalArgumentException("A version needs the norm that introduced it");
        }
        if (contentHash == null || contentHash.isBlank()) {
            throw new IllegalArgumentException("A version needs a content hash");
        }
        if (vigenteDesde.isPresent() && vigenteHasta.isPresent() && !vigenteHasta.get().isAfter(vigenteDesde.get())) {
            throw new IllegalArgumentException("vigenteHasta must be after vigenteDesde");
        }
    }

    /** A version whose end is not known yet; the hash is computed from the text with whitespace runs collapsed. */
    public static VersionBloque of(String texto, LocalDate fechaPublicacion, Optional<LocalDate> vigenteDesde,
                                   String normaModificadora) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("A version needs text");
        }
        return new VersionBloque(texto, fechaPublicacion, vigenteDesde, Optional.empty(), normaModificadora,
                hash(texto));
    }

    VersionBloque endingAt(LocalDate end) {
        return new VersionBloque(texto, fechaPublicacion, vigenteDesde, Optional.of(end), normaModificadora,
                contentHash);
    }

    private static String hash(String texto) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var normalized = texto.strip().replaceAll("\\s+", " ");
            return HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is guaranteed by every JDK", e);
        }
    }
}
