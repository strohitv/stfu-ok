package ink.stroh.stfuok.i18n

import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readLines
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC4 test 2, P1: the colours of both programs come from the palettes (stfu-ok-ui-keys ui/palette/), so a palette
 * switch (high contrast, AC4b's dark mode) reaches every one: no stylesheet or view outside them names a colour.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class ColourLiteralsTest {
    private val root = Path.of("..").toRealPath()

    private val colour = Regex(
        """(?i)#[0-9a-f]{3,8}\b|\b(rgba?|hsba?)\s*\(|:\s*(white|black|red|green|blue|yellow|orange|gray|grey|lightgray|lightgrey|darkgray|darkgrey|silver)\b""",
    )

    @Test
    fun noStylesheetOrViewOutsideThePalettesNamesAColour() {
        val files = root.listDirectoryEntries("stfu-*").map { it.resolve("src/main/resources") }.filter { it.isDirectory() }
            .flatMap { folder -> folder.walk().filter { it.extension in setOf("css", "fxml") }.toList() }
            .filterNot { it.invariantSeparatorsPathString.contains("/ui/palette/") }
        val hits = files.flatMap { file ->
            file.readLines().withIndex().filter { (_, line) -> colour.containsMatchIn(line.substringBefore("/*")) }
                .map { (index, line) -> "${root.relativize(file)}:${index + 1} ${line.trim()}" }
        }

        assertEquals(emptyList(), hits)
    }
}
