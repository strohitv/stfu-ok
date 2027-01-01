package ink.stroh.stfuok.keys

import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.input.KeyCode
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    /** BUG5 test 10: the arrow keys in the list show the chosen page at once, and only that page. */
    @Test
    fun theArrowKeysShowTheChosenPageAndOnlyIt() {
        val view = FxThread.run { view("Ordnerüberwachung", "Templates", "Oberfläche") }

        val state = shown(view) {
            Keys.press(view.sections, KeyCode.DOWN)
            listOf<Any?>(view.shownPage?.text) + view.pages.map { it.parent.isVisible }
        }

        assertEquals(listOf<Any?>("Templates", false, true, false), state)
    }

    /** BUG5 test 11, P7: a page that is not shown (Legacy C# Support off Windows) has no entry, also when it goes later. */
    @Test
    fun aPageThatIsNotVisibleHasNoEntry() {
        val view = FxThread.run { view("Ordnerüberwachung", "Oberfläche", "Legacy C# Support").apply { pages[2].isVisible = false } }

        val listed = shown(view) {
            val before = view.sections.items.map { it.text }
            view.pages[1].isVisible = false
            before to view.sections.items.map { it.text }
        }

        assertEquals(listOf("Ordnerüberwachung", "Oberfläche") to listOf("Ordnerüberwachung"), listed)
    }

    /** BUG5 test 12, P5: Strg+Bild ab / Strg+Bild auf (Cmd on macOS) show the next / previous page, also from inside a page. */
    @Test
    fun theShortcutWithPageDownAndPageUpShowsTheNextAndThePreviousPage() {
        val field = FxThread.run { javafx.scene.control.TextField() }
        val view = FxThread.run {
            SettingsPages().apply {
                pages += SettingsPage("Ordnerüberwachung", field)
                pages += SettingsPage("Templates", Label("x"))
                pages += SettingsPage("Oberfläche", Label("y"))
            }
        }

        val steps = shown(view) {
            val seen = mutableListOf<String?>()
            Keys.press(field, KeyCode.PAGE_DOWN, shortcut = true)
            seen += view.shownPage?.text
            Keys.press(view.sections, KeyCode.PAGE_DOWN, shortcut = true)
            seen += view.shownPage?.text
            Keys.press(view.sections, KeyCode.PAGE_UP, shortcut = true)
            seen += view.shownPage?.text
            seen
        }

        assertEquals(listOf<String?>("Templates", "Oberfläche", "Templates"), steps)
    }

    /** BUG5 test 13, P4: in a short dialog the page scrolls, and the buttons below stay in view (with Reflow, as in the programs). */
    @Test
    fun theButtonsStayInViewInAShortDialog() {
        val save = FxThread.run { javafx.scene.control.Button("Speichern") }
        val bottom = FxThread.run {
            val windows = javafx.collections.FXCollections.observableArrayList<javafx.stage.Window>()
            Reflow.install(windows)
            val view = SettingsPages().apply {
                pages += SettingsPage("Ordnerüberwachung", javafx.scene.layout.Region().apply { setPrefSize(300.0, 1500.0) })
                this.bottom = javafx.scene.layout.HBox(save)
            }
            val stage = Stage().apply { scene = Scene(view, 600.0, 300.0) }
            windows += stage
            stage.show()
            try {
                stage.scene.root.applyCss()
                stage.scene.root.layout()
                save.localToScene(save.layoutBounds).maxY to stage.scene.height
            } finally {
                stage.close()
            }
        }

        assertTrue(bottom.first <= bottom.second, "the button ends at ${bottom.first}, below the window's ${bottom.second}")
    }

    /** BUG5 test 14, P6: the list has a name, each entry reads its heading, and the page reads its heading as its name. */
    @Test
    fun aScreenReaderGetsTheListsNameTheHeadingsAndThePagesName() {
        val view = FxThread.run { view("Ordnerüberwachung", "Templates").apply { sectionsName = "Bereiche der Einstellungen" } }

        val read = shown(view) {
            view.applyCss()
            view.layout()
            val cells = view.sections.lookupAll(".list-cell").filter { (it as javafx.scene.control.ListCell<*>).item != null }
            listOf(
                view.sections.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT),
                cells.map { it.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT) },
                view.pages.map { it.queryAccessibleAttribute(javafx.scene.AccessibleAttribute.TEXT) },
            )
        }

        assertEquals(listOf("Bereiche der Einstellungen", listOf("Ordnerüberwachung", "Templates"), listOf("Ordnerüberwachung", "Templates")), read)
    }

    /** BUG5 test 15, P8: a refused field on another page: its page is shown and the field focused. */
    @Test
    fun showPageOfShowsThePageThatHoldsTheNodeAndFocusesIt() {
        val field = FxThread.run { javafx.scene.control.TextField() }
        val view = FxThread.run {
            SettingsPages().apply {
                pages += SettingsPage("Ordnerüberwachung", Label("x"))
                pages += SettingsPage("Legacy C# Support", javafx.scene.layout.HBox(field))
            }
        }

        val state = shown(view) { stage ->
            view.showPageOf(field)
            listOf(view.shownPage?.text, view.sections.selectionModel.selectedItem?.text, stage.scene.focusOwner === field)
        }

        assertEquals(listOf<Any?>("Legacy C# Support", "Legacy C# Support", true), state)
    }
}
