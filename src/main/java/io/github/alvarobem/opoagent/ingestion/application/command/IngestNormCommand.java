package io.github.alvarobem.opoagent.ingestion.application.command;

/** Intent of RF01: bring one norm of the BOE into the corpus. */
public record IngestNormCommand(String normId) {

    public IngestNormCommand {
        if (normId == null || normId.isBlank()) {
            throw new IllegalArgumentException("A norm id is required");
        }
    }
}
