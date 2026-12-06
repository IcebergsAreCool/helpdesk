package com.example.helpdesk.app;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.example.helpdesk.platform.observability.InModule;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.quarkiverse.mcp.server.Tool;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.persistence.Entity;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import java.lang.annotation.Annotation;
import java.util.List;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/** The rules of the architecture, checked with every build (Chapters 11 and 20). */
@AnalyzeClasses(packages = "com.example.helpdesk",
        importOptions = {ImportOption.DoNotIncludeTests.class, ArchitectureTest.DoNotIncludeTestJars.class})
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_does_not_use_application =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAPackage("..application..")
                    .because("the domain is the innermost part of the core (Chapter 04)");

    @ArchTest
    static final ArchRule modules_do_not_use_each_other =
            slices().matching("com.example.helpdesk.(*)..")
                    .should().notDependOnEachOther()
                    .ignoreDependency(alwaysTrue(),
                            resideInAnyPackage("com.example.helpdesk.kernel..",
                                               "com.example.helpdesk.platform.."))
                    .because("modules talk to each other only through Kafka events");

    @ArchTest
    static final ArchRule only_persistence_adapters_use_entities =
            noClasses().that().resideOutsideOfPackage("..adapters.persistence..")
                    .should().dependOnClassesThat().areAnnotatedWith(Entity.class)
                    .because("a module's tables belong to its persistence adapter");

    @ArchTest
    static final ArchRule every_way_in_says_who_may_use_it =
            methods().that(areEndpointsOrTools())
                    .should(declareWhoMayCallThem())
                    .because("deny-unannotated-endpoints refuses such calls at run time, "
                            + "but the build names the method before anyone calls it (Chapter 17)");

    @ArchTest
    static final ArchRule every_way_in_names_its_module =
            classes().that(haveEndpointsToolsOrConsumers())
                    .and().resideOutsideOfPackage("com.example.helpdesk.platform..")
                    .should().beAnnotatedWith(InModule.class)
                    .because("logs and metrics carry the module that did the work (Chapter 21)");

    private static final List<Class<? extends Annotation>> ENDPOINTS =
            List.of(GET.class, POST.class, PUT.class, DELETE.class, PATCH.class, Tool.class);

    private static final List<Class<? extends Annotation>> DECISIONS =
            List.of(RolesAllowed.class, PermitAll.class, Authenticated.class);

    private static DescribedPredicate<JavaMethod> areEndpointsOrTools() {
        return DescribedPredicate.describe("are REST endpoints or MCP tools",
                method -> ENDPOINTS.stream().anyMatch(method::isAnnotatedWith));
    }

    private static DescribedPredicate<JavaClass> haveEndpointsToolsOrConsumers() {
        return DescribedPredicate.describe("have REST endpoints, MCP tools, or Kafka consumers",
                type -> type.isAnnotatedWith(Path.class) || type.getMethods().stream().anyMatch(method ->
                        method.isAnnotatedWith(Incoming.class) || method.isAnnotatedWith(Tool.class)));
    }

    private static ArchCondition<JavaMethod> declareWhoMayCallThem() {
        return new ArchCondition<>("carry @RolesAllowed, @Authenticated, or a deliberate @PermitAll") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                var decided = DECISIONS.stream().anyMatch(annotation -> method.isAnnotatedWith(annotation)
                        || method.getOwner().isAnnotatedWith(annotation));
                if (!decided) {
                    events.add(SimpleConditionEvent.violated(method,
                            method.getFullName() + " does not say who may call it"));
                }
            }
        };
    }

    /** The test classes of the core modules, which Maven puts on the class path as test jars. */
    static final class DoNotIncludeTestJars implements ImportOption {
        @Override
        public boolean includes(Location location) {
            return !location.contains("-tests.jar") && !location.contains("/test-classes/");
        }
    }
}
