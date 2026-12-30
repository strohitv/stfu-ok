package ink.stroh.stfuok.mock

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import kotlin.test.Test

/** CS7a1 test 12 (P4, DEC Q389 a): the mock is never part of a release: nothing else depends on it. */
class MockArchitectureTest {
    private val production = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .importPackages("ink.stroh.stfuok")

    @Test
    fun noClassOutsideTheMockDependsOnIt() =
        noClasses().that().resideOutsideOfPackage("ink.stroh.stfuok.mock..")
            .should().dependOnClassesThat().resideInAPackage("ink.stroh.stfuok.mock..")
            .check(production)
}
