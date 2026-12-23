package io.github.alvarobem.opoagent.architecture.fixtures.estudio.application.service;

/** Deliberately breaks the rules: neither package is published. */
public record UsesLookalikePackages(io.github.alvarobem.opoagent.architecture.fixtures.preguntas.application.port.internal.Secret secret,
        io.github.alvarobem.opoagent.architecture.fixtures.preguntas.domain.eventstore.Store store) {
}
