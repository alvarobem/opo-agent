package io.github.alvarobem.opoagent.ingestion.application.port.in;

import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult;

/** Lets other modules read what has been ingested, without touching its tables. */
public interface ListCorpusBlocksUseCase {

    ListCorpusBlocksResult list();
}
