package io.github.alvarobem.opoagent.rag.application.port.in;

import io.github.alvarobem.opoagent.rag.application.command.EmbedFragmentsCommand;
import io.github.alvarobem.opoagent.rag.application.result.EmbedFragmentsResult;

/** Embeds the fragments that have no embedding yet. Safe to repeat, and resumes after a crash. */
public interface EmbedFragmentsUseCase {

    EmbedFragmentsResult embed(EmbedFragmentsCommand command);
}
