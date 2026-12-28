package io.github.alvarobem.opoagent.ingestion.adapter.out.console;

import io.github.alvarobem.opoagent.ingestion.application.port.out.IngestionProgressPort;
import org.springframework.stereotype.Component;

import java.io.PrintStream;

/** Prints the progress of an ingestion every 10 %. Norms run concurrently, so a rewriting line would be garbled. */
@Component
class ConsoleIngestionProgress implements IngestionProgressPort {

    private final PrintStream out;

    ConsoleIngestionProgress() {
        this(System.out);
    }

    ConsoleIngestionProgress(PrintStream out) {
        this.out = out;
    }

    @Override
    public synchronized void normStarted(String normId, String title, int totalBlocks) {
        out.printf("%s (%s): %d blocks%n", normId, title, totalBlocks);
    }

    @Override
    public synchronized void blockProcessed(String normId, int processed, int totalBlocks) {
        boolean crossedATenth = processed * 10 / totalBlocks != (processed - 1) * 10 / totalBlocks;
        if (crossedATenth || processed == totalBlocks) {
            out.printf("  %s %d/%d (%d%%)%n", normId, processed, totalBlocks, 100 * processed / totalBlocks);
        }
    }
}
