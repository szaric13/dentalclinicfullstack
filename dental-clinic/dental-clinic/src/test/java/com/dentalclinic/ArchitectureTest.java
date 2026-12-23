package com.dentalclinic;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.dentalclinic", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule modulesHaveNoCycles =
            slices().matching("com.dentalclinic.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule sharedDependsOnNoModule =
            noClasses().that().resideInAPackage("..shared..")
                    .should().dependOnClassesThat(com.tngtech.archunit.base.DescribedPredicate.describe(
                            "are in a feature module", (JavaClass c) -> c.getPackageName().startsWith("com.dentalclinic.")
                                    && !c.getPackageName().startsWith("com.dentalclinic.shared")));

    @ArchTest
    static final ArchRule controllersDoNotUseRepositories =
            noClasses().that().areAnnotatedWith(RestController.class)
                    .should().dependOnClassesThat().areAssignableTo(Repository.class);

    /** Returning an entity once published every patient's password hash. */
    @ArchTest
    static final ArchRule controllersDoNotExposeEntities =
            methods().that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
                    .should(notMentionEntities());

    @ArchTest
    static final ArchRule repositoriesAreNamedConsistently =
            classes().that().areAssignableTo(Repository.class).should().haveSimpleNameEndingWith("Repository");

    private static ArchCondition<JavaMethod> notMentionEntities() {
        return new ArchCondition<>("not have entities in their public signature") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                if (method.getModifiers().contains(com.tngtech.archunit.core.domain.JavaModifier.PRIVATE)
                        || method.getModifiers().contains(com.tngtech.archunit.core.domain.JavaModifier.SYNTHETIC)) {
                    return;
                }
                method.getReturnType().getAllInvolvedRawTypes().stream()
                        .filter(type -> type.isAnnotatedWith(Entity.class))
                        .forEach(type -> events.add(SimpleConditionEvent.violated(method,
                                method.getFullName() + " exposes entity " + type.getSimpleName())));
            }
        };
    }
}
