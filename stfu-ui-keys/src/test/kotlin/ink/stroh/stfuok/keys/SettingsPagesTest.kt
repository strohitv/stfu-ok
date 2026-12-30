package ink.stroh.stfuok.keys

import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals

/** BUG5b (docs/test-lists/BUG5.md P4-P8, DEC Q377): the settings as a list of sections and the chosen section's page. */
class SettingsPagesTest {
    private fun view(vararg headings: String) =
        SettingsPages().apply { headings.forEach { pages += SettingsPage(it, Label("Inhalt von $it")) } }

    /** Shows [view] in a window, runs [block] on the JavaFX thread, closes the window. */
    private fun <T> shown(view: SettingsPages, block: (Stage) -> T): T = FxThread.run {
        val stage = Stage().apply { scene = Scene(view); show() }
        try {
            block(stage)
        } finally {
            stage.close()
        }
    }

    /** BUG5 test 9: the headings in their order; opened, the first page is shown and the list has the focus. */
    @Test
    fun theHeadingsAreListedAndTheFirstPageIsShownWithTheListFocused() {
        val view = FxThread.run { view("Ordnerüberwachung", "Templates", "Oberfläche") }

        val state = shown(view) { stage ->
            listOf(view.sections.items.map { it.text }, view.shownPage?.text, stage.scene.focusOwner === view.sections)
        }

        assertEquals(listOf(listOf("Ordnerüberwachung", "Templates", "Oberfläche"), "Ordnerüberwachung", true), state)
    }
}
