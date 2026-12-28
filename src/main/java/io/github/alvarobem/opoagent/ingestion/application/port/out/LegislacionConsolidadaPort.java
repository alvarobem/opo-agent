package io.github.alvarobem.opoagent.ingestion.application.port.out;

import io.github.alvarobem.opoagent.ingestion.domain.Bloque;
import io.github.alvarobem.opoagent.ingestion.domain.IndiceNorma;
import io.github.alvarobem.opoagent.ingestion.domain.NormaMetadatos;

/** Read access to the BOE consolidated legislation. Every failure is a {@link BoeAccessException}. */
public interface LegislacionConsolidadaPort {

    NormaMetadatos metadatos(String normaId);

    IndiceNorma indice(String normaId);

    Bloque bloque(String normaId, String bloqueId);
}
