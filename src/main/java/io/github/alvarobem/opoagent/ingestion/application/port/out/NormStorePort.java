package io.github.alvarobem.opoagent.ingestion.application.port.out;

import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;

import java.util.Optional;

/** Where the corpus lives. Every write is idempotent: saving the same content twice stores it once. */
public interface NormStorePort {

    /** Inserts the norm or refreshes its title, rank and update date. */
    void saveNorm(NormMetadata norm);

    Optional<Block> findBlock(String normId, String blockId);

    /** Inserts the block's new versions and refreshes the end date of those already stored. The norm must exist. */
    void saveBlock(String normId, Block block);
}
