package ink.stroh.stfuok.playlistservice.mock

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import kotlin.test.Test

/** CS7a3 test 6 (P1, DEC Q392 a): the service mock is never part of a release: nothing else depends on it. */
class MockArchitectureTest {
    private val production = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .importPackages("ink.stroh.stfuok")

    @Test
    fun noClassOutsideTheServiceMockDependsOnIt() =
        noClasses().that().resideOutsideOfPackage("ink.stroh.stfuok.playlistservice.mock..")
            .should().dependOnClassesThat().resideInAPackage("ink.stroh.stfuok.playlistservice.mock..")
            .check(production)
}
