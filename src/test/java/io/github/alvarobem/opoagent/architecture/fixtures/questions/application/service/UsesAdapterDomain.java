package io.github.alvarobem.opoagent.architecture.fixtures.questions.application.service;

/** Deliberately breaks the rules: an adapter sub-package named domain is still an adapter. */
public record UsesAdapterDomain(io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.out.persistence.domain.Row row) {
}
