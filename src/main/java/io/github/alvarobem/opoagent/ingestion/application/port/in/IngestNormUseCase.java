package io.github.alvarobem.opoagent.ingestion.application.port.in;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.result.IngestNormResult;

/** RF01: store a norm with every block and version. Running it again changes nothing. */
public interface IngestNormUseCase {

    IngestNormResult ingest(IngestNormCommand command);
}
