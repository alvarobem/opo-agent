package io.github.alvarobem.opoagent.ingestion.application.port.out;

import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;

import java.time.LocalDate;
import java.util.Optional;

/** Where the corpus lives. Every write is idempotent: saving the same content twice stores it once. */
public interface NormStorePort {

    /** Inserts the norm or refreshes its title, rank and update date. */
    void saveNorm(NormMetadata norm);

    Optional<Block> findBlock(String normId, String blockId);

    /**
     * The BOE index date the stored block was last written for, empty when the block is unknown or was stored
     * without one. A block is finished only when this equals the index date, because {@link #saveBlock} writes both
     * in one transaction.
     */
    Optional<LocalDate> sourceUpdatedOn(String normId, String blockId);

    /**
     * Inserts the block's new versions, refreshes the end date of those already stored and records the index date
     * it was fetched for ({@code null} when the index gave none). The norm must exist.
     */
    void saveBlock(String normId, Block block, LocalDate sourceUpdatedOn);
}
