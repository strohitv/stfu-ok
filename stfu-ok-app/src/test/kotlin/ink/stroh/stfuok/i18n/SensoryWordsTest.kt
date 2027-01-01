package ink.stroh.stfuok.i18n

import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.reader
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC3 test 8, P6 (WCAG 1.3.3): no text tells the user to find something by its place or colour ("the button on the
 * right", "the red entry"). Every text of every bundle is scanned; a hit passes only with its reason below.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class SensoryWordsTest {
    private val root = Path.of("..").toRealPath()

    private val german = Regex("""(?i)(?<![\p{L}])(rechts|links|rote?[nrs]?|grüne?[nrs]?|gelbe?[nrs]?|blaue?[nrs]?|oben|unten)(?![\p{L}])""")
    private val english = Regex("""(?i)(?<![\p{L}])(right|left|red|green|yellow|blue|above|below)(?![\p{L}])""")

    /** Hits that are not about a place or a colour, each with its reason. */
    private val allowed = listOf(
        // A list's order, not a place on the screen: the entry moves one place up or down in its list.
        Regex("""(?i)(nach|ganz) (oben|unten)|um eine Stelle nach (oben|unten)"""),
        // English "left" as in "remaining" (time left, characters left).
        Regex("""(?i)(time|characters?) left|left: """),
        // English "right" as in "now" or "correct".
        Regex("""(?i)right now|are .* right\?"""),
    )

    /** Each text with the words of its language: the base bundles are German, the _en ones English. */
    private fun texts(): List<Pair<String, Regex>> = root.listDirectoryEntries("stfu-*").map { it.resolve("src/main/resources/i18n") }.filter { it.isDirectory() }
        .flatMap { folder -> folder.walk().filter { it.extension == "properties" }.toList() }
        .flatMap { file ->
            val properties = Properties().apply { file.reader().use { load(it) } }
            properties.stringPropertyNames().map { key -> "${file.name} $key=${properties.getProperty(key)}" to if (file.name.contains("_en")) english else german }
        }

    @Test
    fun noTextPointsToAPlaceOrAColour() {
        val hits = texts().filter { (text, words) -> words.containsMatchIn(stripAllowed(text)) }.map { it.first }.sorted()

        assertEquals(emptyList(), hits)
    }

    private fun stripAllowed(text: String) = allowed.fold(text) { rest, reason -> reason.replace(rest, "") }
}
