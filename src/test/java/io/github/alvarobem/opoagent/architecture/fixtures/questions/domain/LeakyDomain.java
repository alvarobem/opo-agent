package io.github.alvarobem.opoagent.architecture.fixtures.questions.domain;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.SomeAdapter;

/** Deliberately breaks the rules: the domain depends on an adapter. */
public record LeakyDomain(SomeAdapter adapter) {
}
