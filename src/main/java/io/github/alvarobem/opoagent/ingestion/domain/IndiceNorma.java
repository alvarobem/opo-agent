package io.github.alvarobem.opoagent.ingestion.domain;

import java.time.LocalDate;
import java.util.List;

/** The blocks of a norm, in source order. */
public record IndiceNorma(String normaId, List<Entrada> entradas) {

    public IndiceNorma {
        if (normaId == null || normaId.isBlank()) {
            throw new IllegalArgumentException("An index needs a norm id");
        }
        entradas = List.copyOf(entradas);
    }

    /** {@code titulo} is empty for blocks the BOE leaves untitled. */
    public record Entrada(String bloqueId, String titulo, LocalDate fechaActualizacion) {

        public Entrada {
            if (bloqueId == null || bloqueId.isBlank()) {
                throw new IllegalArgumentException("An index entry needs a block id");
            }
        }
    }
}
