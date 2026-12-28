package io.github.alvarobem.opoagent.architecture.fixtures.study.application;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.domain.LeakyDomain;

/** Deliberately breaks the rules: skips the other module's input port. */
public record ReachesIntoAnotherModule(LeakyDomain domain) {
}
