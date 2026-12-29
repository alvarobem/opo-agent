package io.github.alvarobem.opoagent.ingestion.application.port.out;

import io.github.alvarobem.opoagent.ingestion.domain.NormBlock;

import java.util.List;

/** Read side of the corpus: what has been ingested so far. */
public interface CorpusReaderPort {

    /** Every stored block with all its versions, ordered by norm and by position in the norm. */
    List<NormBlock> findAllBlocks();
}
