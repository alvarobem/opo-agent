package io.github.alvarobem.opoagent.architecture.fixtures.questions.adapter.in;

import java.sql.SQLException;

/** Violates "no driving adapter imports an infrastructure exception type". */
public class InboundCatchingInfrastructureException {

    void run() {
        try {
            throw new SQLException("down");
        } catch (SQLException e) {
            // translated by an output adapter in real code
        }
    }
}
