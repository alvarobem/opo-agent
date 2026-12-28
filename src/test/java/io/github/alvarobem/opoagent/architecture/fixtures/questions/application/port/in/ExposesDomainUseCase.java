package io.github.alvarobem.opoagent.architecture.fixtures.questions.application.port.in;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.domain.LeakyDomain;

/** Violation fixture: an input port that returns a domain type. */
public interface ExposesDomainUseCase {

    LeakyDomain ask();
}
