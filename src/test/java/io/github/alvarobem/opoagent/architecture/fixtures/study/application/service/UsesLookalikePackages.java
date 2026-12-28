package io.github.alvarobem.opoagent.architecture.fixtures.study.application.service;

/** Deliberately breaks the rules: neither package is published. */
public record UsesLookalikePackages(io.github.alvarobem.opoagent.architecture.fixtures.questions.application.port.internal.Secret secret,
        io.github.alvarobem.opoagent.architecture.fixtures.questions.domain.eventstore.Store store) {
}
