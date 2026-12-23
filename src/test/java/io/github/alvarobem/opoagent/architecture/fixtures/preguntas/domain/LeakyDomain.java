package io.github.alvarobem.opoagent.architecture.fixtures.preguntas.domain;

import io.github.alvarobem.opoagent.architecture.fixtures.preguntas.adapter.SomeAdapter;

/** Deliberately breaks the rules: the domain depends on an adapter. */
public record LeakyDomain(SomeAdapter adapter) {
}
