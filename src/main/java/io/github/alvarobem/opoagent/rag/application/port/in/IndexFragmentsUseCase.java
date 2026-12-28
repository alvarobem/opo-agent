package io.github.alvarobem.opoagent.rag.application.port.in;

import io.github.alvarobem.opoagent.rag.application.command.IndexFragmentsCommand;
import io.github.alvarobem.opoagent.rag.application.result.IndexFragmentsResult;

/** Rebuilds the fragments of every ingested article version. Safe to repeat. */
public interface IndexFragmentsUseCase {

    IndexFragmentsResult index(IndexFragmentsCommand command);
}
