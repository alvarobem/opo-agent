package io.github.alvarobem.opoagent.ingestion.domain;

import java.util.ArrayList;
import java.util.List;

/** A block of a norm (an article, the preamble...) with all its versions in source order. */
public record Bloque(String id, String tipo, String titulo, List<VersionBloque> versiones) {

    public Bloque {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A block needs an id");
        }
        if (versiones == null || versiones.isEmpty()) {
            throw new IllegalArgumentException("A block needs at least one version");
        }
        versiones = List.copyOf(versiones);
    }

    /**
     * Builds the block closing each version's range where the next one starts. The end stays absent when either
     * start is unknown or the next start is not later.
     */
    public static Bloque of(String id, String tipo, String titulo, List<VersionBloque> versiones) {
        var closed = new ArrayList<VersionBloque>(versiones.size());
        for (int i = 0; i < versiones.size(); i++) {
            var version = versiones.get(i);
            if (i + 1 < versiones.size()) {
                var start = version.vigenteDesde();
                var nextStart = versiones.get(i + 1).vigenteDesde();
                if (start.isPresent() && nextStart.isPresent() && nextStart.get().isAfter(start.get())) {
                    version = version.endingAt(nextStart.get());
                }
            }
            closed.add(version);
        }
        return new Bloque(id, tipo, titulo, closed);
    }
}
