package kz.bay.parfume.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "kz.bay.parfume", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest
    static final ArchRule domainDoesNotDependOnOuterLayers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application..", "..api..", "..dto..", "..modules..persistence..", "..integration..persistence..", "..platform..")
            .because("domain objects must not depend on orchestration or transport");

    @ArchTest
    static final ArchRule controllersDoNotAccessPersistence = noClasses()
            .that().resideInAnyPackage("..modules..api..", "..integration..api..")
            .should().dependOnClassesThat().resideInAPackage("..persistence..");

    @ArchTest
    static final ArchRule controllersDoNotExposeEntities = noClasses()
            .that().resideInAnyPackage("..modules..api..", "..integration..api..")
            .should().dependOnClassesThat().areAnnotatedWith(jakarta.persistence.Entity.class);

    @ArchTest
    static final ArchRule businessDoesNotDependOnTelegram = noClasses()
            .that().resideInAPackage("..modules..")
            .should().dependOnClassesThat().resideInAPackage("..integration..");

    @ArchTest
    static final ArchRule applicationDoesNotDependOnControllers = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..modules..api..", "..integration..api..");

    @ArchTest
    static final ArchRule persistenceDoesNotDependOnUseCases = noClasses()
            .that().resideInAPackage("..modules..persistence..")
            .should().dependOnClassesThat().resideInAnyPackage("..application..", "..api..", "..dto..");

    @ArchTest
    static final ArchRule sharedDoesNotDependOnFeatures = noClasses()
            .that().resideInAPackage("..shared..")
            .should().dependOnClassesThat().resideInAnyPackage("..modules..", "..integration..", "..platform..", "..bootstrap..");
}
