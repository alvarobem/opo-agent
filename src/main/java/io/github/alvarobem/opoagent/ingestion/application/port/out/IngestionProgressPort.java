package io.github.alvarobem.opoagent.ingestion.application.port.out;

/** Tells whoever started an ingestion how far it is. Calls may come from several threads. */
public interface IngestionProgressPort {

    void normStarted(String normId, String title, int totalBlocks);

    /** {@code processed} counts blocks finished so far, skipped ones included. */
    void blockProcessed(String normId, int processed, int totalBlocks);
}
