package io.github.alvarobem.opoagent.ingesta.application.port.out;

import io.github.alvarobem.opoagent.ingesta.domain.Bloque;
import io.github.alvarobem.opoagent.ingesta.domain.IndiceNorma;
import io.github.alvarobem.opoagent.ingesta.domain.NormaMetadatos;

/** Read access to the BOE consolidated legislation. Every failure is a {@link BoeAccessException}. */
public interface LegislacionConsolidadaPort {

    NormaMetadatos metadatos(String normaId);

    IndiceNorma indice(String normaId);

    Bloque bloque(String normaId, String bloqueId);
}
