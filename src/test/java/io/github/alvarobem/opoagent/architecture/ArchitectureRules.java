package io.github.alvarobem.opoagent.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;

import java.util.List;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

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
                inputPortsExposeNoDomainTypes(root),
                drivingAdaptersDoNotUseDomainTypes(root),
                sharedDependsOnNoModule(root),
                modulesAreFreeOfCycles(root),
                inboundAdaptersDoNotUseOutboundAdapters(root),
                outboundAdaptersDoNotUseInboundAdapters(root),
                drivingAdaptersImportNoInfrastructureExceptions(root));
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
                .should(new ArchCondition<JavaClass>("reach other modules only through port.in (with its command, query and result models) or domain.event") {
                    @Override
                    public void check(JavaClass origin, ConditionEvents events) {
                        String own = module(origin, root);
                        origin.getDirectDependenciesFromSelf().forEach(dependency -> {
                            JavaClass target = dependency.getTargetClass();
                            String other = module(target, root);
                            boolean foreign = !own.isEmpty() && !other.isEmpty()
                                    && !other.equals("shared") && !other.equals(own);
                            boolean published = isUnder(target, root + "." + other + ".application.port.in")
                                    || isUnder(target, root + "." + other + ".application.command")
                                    || isUnder(target, root + "." + other + ".application.query")
                                    || isUnder(target, root + "." + other + ".application.result")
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

    /** Input ports speak in Command, Query and Result models of the application, never in domain types. */
    private static ArchRule inputPortsExposeNoDomainTypes(String root) {
        return noClasses().that(describe("are input ports or their Command, Query and Result models",
                        type -> isInModuleSubPackage(type, root, "application.port.in")
                                || isInModuleSubPackage(type, root, "application.command")
                                || isInModuleSubPackage(type, root, "application.query")
                                || isInModuleSubPackage(type, root, "application.result")))
                .should().dependOnClassesThat(describe("belong to a domain layer", type -> isAnyDomain(type, root)))
                .allowEmptyShould(true);
    }

    /** Driving adapters map Result to their own response model: they never touch domain types. */
    private static ArchRule drivingAdaptersDoNotUseDomainTypes(String root) {
        return noClasses().that(describe("are driving adapters", type -> isInModuleSubPackage(type, root, "adapter.in")))
                .should().dependOnClassesThat(describe("belong to a domain layer", type -> isAnyDomain(type, root)))
                .allowEmptyShould(true);
    }

    /** Driving and driven adapters of a module share nothing directly: they meet in application or domain. */
    private static ArchRule inboundAdaptersDoNotUseOutboundAdapters(String root) {
        return noClasses().that(describe("are driving adapters", type -> isInModuleSubPackage(type, root, "adapter.in")))
                .should().dependOnClassesThat(describe("are driven adapters",
                        type -> isInModuleSubPackage(type, root, "adapter.out")))
                .allowEmptyShould(true);
    }

    private static ArchRule outboundAdaptersDoNotUseInboundAdapters(String root) {
        return noClasses().that(describe("are driven adapters", type -> isInModuleSubPackage(type, root, "adapter.out")))
                .should().dependOnClassesThat(describe("are driving adapters",
                        type -> isInModuleSubPackage(type, root, "adapter.in")))
                .allowEmptyShould(true);
    }

    /** Errors cross layers translated: a driving adapter handles application exceptions, never JDBC ones. */
    private static ArchRule drivingAdaptersImportNoInfrastructureExceptions(String root) {
        return noClasses().that(describe("are driving adapters", type -> isInModuleSubPackage(type, root, "adapter.in")))
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.dao..", "java.sql..", "javax.sql..")
                .allowEmptyShould(true);
    }

    private static ArchRule sharedDependsOnNoModule(String root) {
        return classes().that().resideInAPackage(root + ".shared..")
                .should().onlyDependOnClassesThat(describe("belong to the JDK or shared",
                        target -> isJdk(target) || isUnder(target, root + ".shared")))
                .allowEmptyShould(true);
    }

    /** Each module is a slice; config and shared are not modules, so they never take part in a cycle. */
    private static ArchRule modulesAreFreeOfCycles(String root) {
        return slices().assignedFrom(new SliceAssignment() {
                    @Override
                    public SliceIdentifier getIdentifierOf(JavaClass type) {
                        String module = module(type, root);
                        return module.isEmpty() || module.equals("shared")
                                ? SliceIdentifier.ignore()
                                : SliceIdentifier.of(module);
                    }

                    @Override
                    public String getDescription() {
                        return "modules below " + root;
                    }
                })
                .should().beFreeOfCycles()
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

    private static boolean isInModuleSubPackage(JavaClass type, String root, String subPackage) {
        String module = module(type, root);
        return !module.isEmpty() && isUnder(type, root + "." + module + "." + subPackage);
    }

    private static boolean isAnyDomain(JavaClass type, String root) {
        return isLayer(type, root, "domain");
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
