package io.github.alvarobem.opoagent.ingestion.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** What the BOE says about a norm as a whole. {@code fechaActualizacion} must be shown to the user (BOE terms). */
public record NormaMetadatos(
        String id,
        String titulo,
        String rango,
        LocalDate fechaPublicacion,
        Optional<LocalDate> fechaVigencia,
        Instant fechaActualizacion,
        boolean derogada,
        boolean anulada,
        String urlHtmlConsolidada) {

    public NormaMetadatos {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A norm needs an id");
        }
        Objects.requireNonNull(titulo, "titulo");
        Objects.requireNonNull(rango, "rango");
        Objects.requireNonNull(fechaPublicacion, "fechaPublicacion");
        Objects.requireNonNull(fechaVigencia, "fechaVigencia");
        Objects.requireNonNull(fechaActualizacion, "fechaActualizacion");
        Objects.requireNonNull(urlHtmlConsolidada, "urlHtmlConsolidada");
    }
}
