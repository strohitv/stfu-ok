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
    private val core = root.resolve("stfu-ok-core")
    private val uiBundle = root.resolve("stfu-ok-adapter-ui/src/main/resources/i18n/messages.properties")

    private fun keys(file: Path): Set<String> = Properties().apply { file.reader().use { load(it) } }.stringPropertyNames()

    private fun files(module: Path, folder: String, extension: String): List<Path> {
        val start = module.resolve(folder)
        return if (start.isDirectory()) start.walk().filter { it.extension == extension }.sorted().toList() else emptyList()
    }

    private val modules = root.listDirectoryEntries("stfu-*").filter { it.resolve("src/main").isDirectory() }.sorted()
    private val fxmlFiles = modules.flatMap { files(it, "src/main/resources", "fxml") }

    /** The bundles of a module under i18n/: base name to the base file and the files of other languages. */
    private fun bundles(module: Path): Map<String, List<Path>> = files(module, "src/main/resources/i18n", "properties")
        .groupBy { it.name.removeSuffix(".properties").substringBefore('_') }

    private fun source(module: Path) = files(module, "src/main/kotlin", "kt").joinToString("\n") { it.readText() }

    @Test
    fun everyMessageKeyOfTheCoreHasAGermanTextInTheUiBundle() {
        val used = ErrorCode.entries.map { it.messageKey }.toSet() + I18nChecks.keysInSource(source(core), null)

        assertEquals(emptySet(), used - keys(uiBundle))
    }

    /** Each FXML view takes its texts from its own module's bundles (stfu-ok's UI bundle, the window's own, PS7a P2). */
    @Test
    fun everyKeyOfAnFxmlViewIsInItsModulesBundles() {
        val missing = modules.flatMap { module ->
            val known = bundles(module).values.flatten().filter { '_' !in it.name }.flatMap { keys(it) }.toSet()
            files(module, "src/main/resources", "fxml").map { it.name to I18nChecks.keysInFxml(it.readText()) - known }
        }.toMap().filterValues { it.isNotEmpty() }

        assertEquals(emptyMap(), missing)
    }

    @Test
    fun fxmlViewsHaveNoTextThatIsNoKey() {
        val texts = fxmlFiles.associate { it.name to I18nChecks.textsWithoutKey(it.readText()) }.filterValues { it.isNotEmpty() }

        assertEquals(emptyMap(), texts)
    }

    /** Keys written in a module's code, recognised by the first part of its own keys, are in its bundles. */
    @Test
    fun everyKeyInTheCodeOfAModuleIsInItsBundles() {
        val missing = modules.associate { module ->
            val known = bundles(module).values.flatten().filter { '_' !in it.name }.flatMap { keys(it) }.toSet()
            module.name to I18nChecks.keysInSource(source(module), known.map { it.substringBefore('.') }.toSet()) - known
        }.filterValues { it.isNotEmpty() }

        assertEquals(emptyMap(), missing)
    }

    /** A language file (messages_en.properties) has exactly the keys of its base file. */
    /** Every text of every bundle as "<file> <key>" to the text. */
    private fun texts(): List<Pair<String, String>> = modules.flatMap { bundles(it).values.flatten() }.flatMap { file ->
        Properties().apply { file.reader().use { load(it) } }.let { texts -> texts.stringPropertyNames().sorted().map { "${file.name} $it" to texts.getProperty(it) } }
    }

    /**
     * RN3 test 18 (DEC "Answers to the RN1 questions", Q400 a): the user sees the name as "STFU-OK"; "stfu-ok" in lowercase
     * only inside a file, folder, JAR or program name (stfu-ok-playlistservice.jar).
     */
    @Test
    fun noTextWritesTheNameInLowercaseOutsideAFileName() {
        val alone = Regex("""(?<![\w./\\-])stfu-ok(?![\w-]|\.\w)""")

        assertEquals(emptyList(), texts().filter { (_, text) -> alone.containsMatchIn(text) }.map { it.first })
    }

    /**
     * RN3 test 19 (Q400 a): plain "STFU" is the old app: it appears only as the old installation ("alte
     * STFU-Installation", "old STFU installation") and its files (STFU.AutoUploader.exe, STFU.Lib...dll).
     */
    @Test
    fun plainStfuNamesOnlyTheOldApp() {
        val plain = Regex("""\bSTFU\b(?!-OK|-Installation| installation|\.AutoUploader|\.Lib)""")

        assertEquals(emptyList(), texts().filter { (_, text) -> plain.containsMatchIn(text) }.map { it.first })
    }

    /** CS6 test 10 (DEC "Answers to the CS1 questions"): the feature is called "Legacy C# Support"; no text says "veraltet". */
    @Test
    fun noTextCallsLegacyCSharpSupportVeraltet() {
        val found = modules.flatMap { bundles(it).values.flatten() }.flatMap { file ->
            Properties().apply { file.reader().use { load(it) } }.let { texts ->
                texts.stringPropertyNames().filter { texts.getProperty(it).contains("veraltet", ignoreCase = true) }.map { "${file.name} $it" }
            }
        }

        assertEquals(emptyList(), found)
    }

    @Test
    fun otherLanguagesHaveExactlyTheKeysOfTheBase() {
        val mismatches = modules.flatMap { bundles(it).values }.flatMap { files ->
            val base = files.single { '_' !in it.name }
            (files - base).map { it.name to I18nChecks.languageMismatch(keys(base), keys(it)) }
        }.filter { (_, mismatch) -> mismatch.missing.isNotEmpty() || mismatch.extra.isNotEmpty() }

        assertEquals(emptyList(), mismatches)
    }

    /** DEC X3, Q244: every bundle has an English file whose texts use the same placeholders as the German ones. */
    @Test
    fun everyBundleHasEnglishWithTheSamePlaceholders() {
        val placeholder = Regex("\\{[^}]*}")
        fun values(file: Path) = Properties().apply { file.reader().use { load(it) } }
        val problems = modules.flatMap { bundles(it).values }.flatMap { files ->
            val base = files.single { '_' !in it.name }
            val english = files.singleOrNull { it.name.endsWith("_en.properties") } ?: return@flatMap listOf("${base.name}: no English file")
            val de = values(base)
            val en = values(english)
            de.stringPropertyNames().filter { key ->
                placeholder.findAll(de.getProperty(key)).map { it.value }.toSet() != placeholder.findAll(en.getProperty(key).orEmpty()).map { it.value }.toSet()
            }.map { "${english.name}: $it" }
        }

        assertEquals(emptyList(), problems)
    }

    @Test
    fun theChecksSeeTheBundlesAndViews() {
        assertEquals(setOf("desktop", "keys", "mail", "messages", "persistence", "playlistservice-control", "playlistservice-setup", "playlistservice-window", "youtube"), modules.flatMap { bundles(it).keys }.toSet())
        assertEquals(setOf("add-videos.fxml", "archive.fxml", "date-time-field.fxml", "edit-video.fxml", "main.fxml", "notification-settings-editor.fxml", "paths.fxml", "paths-dialog.fxml", "playlist-target-editor.fxml", "playlists.fxml", "playlistservice-control.fxml", "playlistservice-control-settings.fxml", "playlistservice-not-set-up.fxml", "playlistservice-sign-in.fxml", "playlistservice-task-dialog.fxml", "playlistservice-window.fxml", "processes.fxml", "queue.fxml", "release-notes.fxml", "run-control.fxml", "select-template.fxml", "settings.fxml", "settings-pages.fxml", "shortcuts.fxml", "sign-in.fxml", "speed-limit.fxml", "start-time-settings.fxml", "start-times.fxml", "template-bin.fxml", "templates.fxml", "update.fxml", "upload-item.fxml", "video-details-editor.fxml", "watch-path-item.fxml"), fxmlFiles.map { it.name }.toSet())
    }
}
