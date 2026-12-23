package io.github.alvarobem.opoagent.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.util.List;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** The dependency rules of AGENTS.md, for any root package. */
final class ArchitectureRules {

    private static final Set<String> ALLOWED_SPRING_IN_APPLICATION = Set.of(
            "org.springframework.stereotype.Service",
            "org.springframework.transaction.annotation.Transactional");

    private ArchitectureRules() {
    }

    static List<ArchRule> forRoot(String root) {
        return List.of(
                domainDependsOnlyOnTheJdkAndDomain(root),
                applicationDependsOnlyOnDomainAndPorts(root),
                springAiStaysAtTheEdge(root),
                modulesTalkThroughInputPortsOrEvents(root),
                drivingAdapterModulesHaveNoBusinessLogic(root),
                sharedDependsOnNoModule(root));
    }

    private static ArchRule domainDependsOnlyOnTheJdkAndDomain(String root) {
        return classes().that(describe("are in a domain layer", type -> isLayer(type, root, "domain")))
                .should().onlyDependOnClassesThat(describe("belong to the JDK or a domain package",
                        target -> isJdk(target) || isLayer(target, root, "domain")
                                || isUnder(target, root + ".shared")))
                .allowEmptyShould(true);
    }

    private static ArchRule applicationDependsOnlyOnDomainAndPorts(String root) {
        return classes().that(describe("are in an application layer", type -> isLayer(type, root, "application")))
                .should().onlyDependOnClassesThat(describe("belong to the JDK, domain, application or shared",
                        target -> isJdk(target)
                                || isLayer(target, root, "domain")
                                || isLayer(target, root, "application")
                                || isUnder(target, root + ".shared")
                                || ALLOWED_SPRING_IN_APPLICATION.contains(target.getName())))
                .allowEmptyShould(true);
    }

    private static ArchRule springAiStaysAtTheEdge(String root) {
        return noClasses().that().resideInAPackage(root + "..")
                .and().resideOutsideOfPackages("..adapter..", "..config..", root + ".canales..", root + ".mcp..")
                .should().dependOnClassesThat().resideInAPackage("org.springframework.ai..")
                .allowEmptyShould(true);
    }

    private static ArchRule modulesTalkThroughInputPortsOrEvents(String root) {
        return classes().that().resideInAPackage(root + "..")
                .should(new ArchCondition<JavaClass>("reach other modules only through port.in or domain.event") {
                    @Override
                    public void check(JavaClass origin, ConditionEvents events) {
                        String own = module(origin, root);
                        origin.getDirectDependenciesFromSelf().forEach(dependency -> {
                            JavaClass target = dependency.getTargetClass();
                            String other = module(target, root);
                            boolean foreign = !own.isEmpty() && !other.isEmpty()
                                    && !other.equals("shared") && !other.equals(own);
                            boolean published = isUnder(target, root + "." + other + ".application.port.in")
                                    || isUnder(target, root + "." + other + ".domain.event");
                            if (foreign && !published) {
                                events.add(SimpleConditionEvent.violated(origin, dependency.getDescription()));
                            }
                        });
                    }
                })
                .allowEmptyShould(true);
    }

    private static ArchRule drivingAdapterModulesHaveNoBusinessLogic(String root) {
        return noClasses().should().resideInAnyPackage(
                        root + ".canales..domain..", root + ".canales..application..",
                        root + ".mcp..domain..", root + ".mcp..application..")
                .allowEmptyShould(true);
    }

    private static ArchRule sharedDependsOnNoModule(String root) {
        return classes().that().resideInAPackage(root + ".shared..")
                .should().onlyDependOnClassesThat(describe("belong to the JDK or shared",
                        target -> isJdk(target) || isUnder(target, root + ".shared")))
                .allowEmptyShould(true);
    }

    static JavaClasses importProductionClasses(String root) {
        return new com.tngtech.archunit.core.importer.ClassFileImporter()
                .withImportOption(new com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests())
                .importPackages(root);
    }

    private static DescribedPredicate<JavaClass> describe(String description,
            java.util.function.Predicate<JavaClass> predicate) {
        return DescribedPredicate.describe(description, predicate::test);
    }

    private static boolean isJdk(JavaClass type) {
        JavaClass base = type.isArray() ? type.getBaseComponentType() : type;
        return base.isPrimitive()
                || base.getPackageName().startsWith("java.") && !base.getPackageName().startsWith("java.sql");
    }

    private static boolean isUnder(JavaClass type, String packageName) {
        String name = type.getPackageName();
        return name.equals(packageName) || name.startsWith(packageName + ".");
    }

    /** The layer is the package right below the module: root.module.layer. */
    private static boolean isLayer(JavaClass type, String root, String layer) {
        String module = module(type, root);
        return !module.isEmpty() && isUnder(type, root + "." + module + "." + layer);
    }

    private static String module(JavaClass type, String root) {
        String name = type.getPackageName();
        if (!name.startsWith(root + ".")) {
            return "";
        }
        String rest = name.substring(root.length() + 1);
        int dot = rest.indexOf('.');
        String module = dot < 0 ? rest : rest.substring(0, dot);
        return module.equals("config") ? "" : module;
    }
}
