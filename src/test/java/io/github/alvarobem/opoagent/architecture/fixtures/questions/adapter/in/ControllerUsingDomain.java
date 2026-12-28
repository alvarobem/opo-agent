package io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.in;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.domain.LeakyDomain;

/** Violation fixture: a driving adapter that handles a domain type. */
public record ControllerUsingDomain(LeakyDomain leaked) {
}
