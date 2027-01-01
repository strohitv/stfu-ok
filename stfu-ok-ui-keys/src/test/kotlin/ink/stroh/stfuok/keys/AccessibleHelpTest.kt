package ink.stroh.stfuok.keys

import javafx.scene.control.Button
import javafx.scene.control.ScrollPane
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import javafx.scene.control.Tooltip
import javafx.scene.layout.VBox
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC3 test 7, P5, P7: a control's tooltip is its help for screen readers; a field's error comes first while it shows. */
class AccessibleHelpTest {
    @Test
    fun aTooltipBecomesTheHelpAlsoDeepInsideTabsGroupsAndScrollPanes() {
        val help = FxThread.run {
            val button = Button("+").apply { tooltip = Tooltip("Videos hinzufügen (Strg+N)") }
            val root = TabPane(Tab("Allgemein", ScrollPane(TitledPane("Gruppe", VBox(button)))))

            AccessibleHelp.fromTooltips(root)

            button.accessibleHelp
        }

        assertEquals("Videos hinzufügen (Strg+N)", help)
    }

    @Test
    fun aTooltipSetOrChangedLaterIsFollowed() {
        val help = FxThread.run {
            val button = Button("+")
            AccessibleHelp.fromTooltips(VBox(button))
            val before = button.accessibleHelp
            button.tooltip = Tooltip("Hinzufügen")
            val set = button.accessibleHelp
            button.tooltip.text = "Videos hinzufügen"
            listOf(before, set, button.accessibleHelp)
        }

        assertEquals(listOf(null, "Hinzufügen", "Videos hinzufügen"), help)
    }

    @Test
    fun aFieldsErrorIsItsHelpWhileItShows() {
        val help = FxThread.run {
            val field = TextField().apply { tooltip = Tooltip("Tags, durch Kommas getrennt") }
            AccessibleHelp.fromTooltips(VBox(field))
            AccessibleHelp.showError(field, "Ein Tag ist länger als 100 Zeichen.")
            val shown = field.accessibleHelp
            AccessibleHelp.showError(field, null)
            listOf(shown, field.accessibleHelp)
        }

        assertEquals(listOf("Ein Tag ist länger als 100 Zeichen.", "Tags, durch Kommas getrennt"), help)
    }

    /** AC3 test 9, P7: a note shown next to a field (an error, a count) is the field's help while it is not blank. */
    @Test
    fun aNoteNextToAFieldIsItsHelpWhileItShows() {
        val help = FxThread.run {
            val note = javafx.beans.property.SimpleStringProperty("")
            val field = TextField().apply { tooltip = Tooltip("Tags") }
            AccessibleHelp.fromTooltips(VBox(field))
            AccessibleHelp.showNote(field, note)
            val before = field.accessibleHelp
            note.set("Ein Tag ist zu lang.")
            val shown = field.accessibleHelp
            note.set("")
            listOf(before, shown, field.accessibleHelp)
        }

        assertEquals(listOf("Tags", "Ein Tag ist zu lang.", "Tags"), help)
    }

    /** AC4 test 10, P6 (WCAG 1.4.13): a tooltip stays while pointed at (no 5 s limit) and waits before it hides. */
    @Test
    fun aTooltipStaysAndWaitsBeforeItHides() {
        val timing = FxThread.run {
            val early = Button("+").apply { tooltip = Tooltip("Hinzufügen") }
            val late = Button("-")
            AccessibleHelp.fromTooltips(VBox(early, late))
            late.tooltip = Tooltip("Entfernen")
            listOf(early.tooltip, late.tooltip).map { listOf(it.showDuration, it.hideDelay) }
        }

        assertEquals(List(2) { listOf(javafx.util.Duration.INDEFINITE, javafx.util.Duration.millis(1500.0)) }, timing)
    }
}
