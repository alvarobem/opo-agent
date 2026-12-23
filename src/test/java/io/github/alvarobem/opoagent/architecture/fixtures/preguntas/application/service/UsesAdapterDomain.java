package io.github.alvarobem.opoagent.architecture.fixtures.preguntas.application.service;

/** Deliberately breaks the rules: an adapter sub-package named domain is still an adapter. */
public record UsesAdapterDomain(io.github.alvarobem.opoagent.architecture.fixtures.preguntas.adapter.out.persistence.domain.Row row) {
}
