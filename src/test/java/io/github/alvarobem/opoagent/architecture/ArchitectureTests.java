package io.github.alvarobem.opoagent.architecture;

import org.junit.jupiter.api.Test;

class ArchitectureTests {

    private static final String ROOT = "io.github.alvarobem.opoagent";

    @Test
    void productionCodeRespectsTheDependencyRules() {
        var classes = ArchitectureRules.importProductionClasses(ROOT);

        ArchitectureRules.forRoot(ROOT).forEach(rule -> rule.check(classes));
    }
}
