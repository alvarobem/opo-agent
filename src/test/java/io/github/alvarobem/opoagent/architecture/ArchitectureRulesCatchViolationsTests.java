package io.github.alvarobem.opoagent.architecture;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureRulesCatchViolationsTests {

    private static final String FIXTURES = "io.github.alvarobem.opoagent.architecture.fixtures";

    @Test
    void reportsDomainLeaksCrossModuleShortcutsAndDomainTypesAtTheEdges() {
        var classes = new ClassFileImporter().importPackages(FIXTURES);

        var violations = ArchitectureRules.forRoot(FIXTURES).stream()
                .map((ArchRule rule) -> rule.evaluate(classes))
                .flatMap(result -> result.getFailureReport().getDetails().stream())
                .toList();

        assertThat(violations)
                .anyMatch(detail -> detail.contains("LeakyDomain") && detail.contains("SomeAdapter"))
                .anyMatch(detail -> detail.contains("ReachesIntoAnotherModule") && detail.contains("LeakyDomain"))
                .anyMatch(detail -> detail.contains("UsesLookalikePackages") && detail.contains("Secret"))
                .anyMatch(detail -> detail.contains("UsesLookalikePackages") && detail.contains("Store"))
                .anyMatch(detail -> detail.contains("UsesAdapterDomain") && detail.contains("Row"))
                .anyMatch(detail -> detail.contains("ExposesDomainUseCase") && detail.contains("LeakyDomain"))
                .anyMatch(detail -> detail.contains("ControllerUsingDomain") && detail.contains("LeakyDomain"));
    }

    @Test
    void reportsCyclesBetweenModules() {
        // Under this root the fixture packages adapter and domain depend on each other
        // (LeakyDomain -> SomeAdapter, ControllerUsingDomain -> LeakyDomain).
        var root = FIXTURES + ".questions";
        var classes = new ClassFileImporter().importPackages(root);

        var violations = ArchitectureRules.forRoot(root).stream()
                .map((ArchRule rule) -> rule.evaluate(classes))
                .flatMap(result -> result.getFailureReport().getDetails().stream())
                .toList();

        assertThat(violations).anyMatch(detail -> detail.contains("Cycle detected"));
    }

    @Test
    void reportsInboundOutboundCouplingAndInfrastructureExceptionsInDrivingAdapters() {
        var classes = new ClassFileImporter().importPackages(FIXTURES);

        var violations = ArchitectureRules.forRoot(FIXTURES).stream()
                .map((ArchRule rule) -> rule.evaluate(classes))
                .flatMap(result -> result.getFailureReport().getDetails().stream())
                .toList();

        assertThat(violations)
                .anyMatch(detail -> detail.contains("InboundUsingOutbound") && detail.contains("Row"))
                .anyMatch(detail -> detail.contains("OutboundUsingInbound")
                        && detail.contains("ControllerUsingDomain"))
                .anyMatch(detail -> detail.contains("InboundCatchingInfrastructureException")
                        && detail.contains("SQLException"));
    }
}
