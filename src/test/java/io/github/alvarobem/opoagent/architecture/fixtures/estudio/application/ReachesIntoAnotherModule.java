package io.github.alvarobem.opoagent.architecture.fixtures.estudio.application;

import io.github.alvarobem.opoagent.architecture.fixtures.preguntas.domain.LeakyDomain;

/** Deliberately breaks the rules: skips the other module's input port. */
public record ReachesIntoAnotherModule(LeakyDomain domain) {
}
