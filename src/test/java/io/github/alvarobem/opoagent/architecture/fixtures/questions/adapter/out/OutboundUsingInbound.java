package io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.out;

import io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.in.ControllerUsingDomain;

/** Violates "adapter.out never depends on adapter.in". */
public class OutboundUsingInbound {

    ControllerUsingDomain controller;
}
