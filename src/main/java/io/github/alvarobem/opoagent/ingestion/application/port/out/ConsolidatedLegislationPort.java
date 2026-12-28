package io.github.alvarobem.opoagent.ingestion.application.port.out;

import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;

/** Read access to the BOE consolidated legislation. Every failure is a {@link BoeAccessException}. */
public interface ConsolidatedLegislationPort {

    NormMetadata metadata(String normId);

    NormIndex index(String normId);

    Block block(String normId, String blockId);
}
