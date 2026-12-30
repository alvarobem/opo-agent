package io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.in;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.out.persistence.domain.Row;

/** Violates "adapter.in never depends on adapter.out". */
public class InboundUsingOutbound {

    Row row;
}
