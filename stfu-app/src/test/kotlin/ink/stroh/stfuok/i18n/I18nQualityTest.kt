package ink.stroh.stfuok.i18n

import ink.stroh.stfuok.core.port.inbound.ErrorCode
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.reader
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The i18n quality checks over the whole repository (spec/12, DEC Q135, Q136): read from the source folders of all
 * modules, so a key that is missing fails the build of the app.
 */
@OptIn(ExperimentalPathApi::class)
class I18nQualityTest {
    private val root = Path.of("..").toRealPath()
    private val core = root.resolve("stfu-core")
    private val uiBundle = root.resolve("stfu-adapter-ui/src/main/resources/i18n/messages.properties")

    private fun keys(file: Path): Set<String> = Properties().apply { file.reader().use { load(it) } }.stringPropertyNames()

    private fun files(module: Path, folder: String, extension: String): List<Path> {
        val start = module.resolve(folder)
        return if (start.isDirectory()) start.walk().filter { it.extension == extension }.sorted().toList() else emptyList()
    }

    private fun source(module: Path) = files(module, "src/main/kotlin", "kt").joinToString("\n") { it.readText() }

    @Test
    fun everyMessageKeyOfTheCoreHasAGermanTextInTheUiBundle() {
        val used = ErrorCode.entries.map { it.messageKey }.toSet() + I18nChecks.keysInSource(source(core), null)

        assertEquals(emptySet(), used - keys(uiBundle))
    }
}
