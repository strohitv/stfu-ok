package ink.stroh.stfuok.adapter.ui.keys

import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** KB3 tests 6 and 7: the keys written in the views (menu accelerators and button shortcuts) keep the table's rules. */
class FxmlShortcutsTest {
    private val views: List<Path> = Files.walk(Path.of("src/main/resources/ui")).use { paths -> paths.filter { it.extension == "fxml" }.toList() }

    /** Every key of [view]: accelerators, shortcuts ("A, B" are two), Enter of a default and Esc of a cancel button. */
    private fun keys(view: Path): List<String> = scopedKeys(view).map { it.first }

    /** The keys with the list they act on (`shortcutFor`, KB3 PC1), null for the whole window. */
    private fun scopedKeys(view: Path): List<Pair<String, String?>> {
        // A menu entry that presses a button (MenuEntries) repeats that button's key: one meaning, counted once.
        val text = view.readText().replace(Regex("""accelerator="[^"]+"(?=><properties fires=)"""), "")
        val written = Regex("""(?:accelerator|shortcut)="([^"]+)"(?:\s+shortcutFor="([^"]+)")?""").findAll(text).flatMap { match ->
            match.groupValues[1].split(',').map { it.trim() to match.groupValues[2].ifEmpty { null } }
        }
        val enter = Regex("""defaultButton="true"""").findAll(text).map { "Enter" to null }
        val esc = Regex("""cancelButton="true"""").findAll(text).map { "Esc" to null }
        return (written + enter + esc).toList()
    }

    /** Test 6, table 12-shortcuts.md section 1: what a terminal cannot deliver or the editing keys use is not a shortcut. */
    @Test
    fun everyKeyParsesAndKeepsTheRules() {
        val ruledOut = setOf(KeyCode.I, KeyCode.M, KeyCode.H, KeyCode.J, KeyCode.B, KeyCode.W, KeyCode.A, KeyCode.C, KeyCode.V, KeyCode.X, KeyCode.Z, KeyCode.Y, KeyCode.OPEN_BRACKET)
        val broken = views.flatMap { view ->
            keys(view).filter { written ->
                val key = KeyCombination.valueOf(written) as KeyCodeCombination
                val ctrl = key.shortcut == KeyCombination.ModifierValue.DOWN || key.control == KeyCombination.ModifierValue.DOWN
                ctrl && (key.code in ruledOut || key.code.isDigitKey || key.shift == KeyCombination.ModifierValue.DOWN)
            }.map { "${view.fileName}: $it" }
        }

        assertEquals(emptyList(), broken)
        assertTrue(views.sumOf { keys(it).size } > 20, "the keys were found")
    }

    /** Test 7, DEC Q335 a: within one view no key has two meanings; a key for another list (`shortcutFor`) is another meaning. */
    @Test
    fun noKeyHasTwoMeaningsInOneView() {
        val twice = views.flatMap { view ->
            scopedKeys(view).map { (key, list) -> KeyCombination.valueOf(key).name + (list?.let { " for $it" } ?: "") }
                .groupingBy { it }.eachCount().filterValues { it > 1 }.keys.map { "${view.fileName}: $it" }
        }

        assertEquals(emptyList(), twice)
    }
}
