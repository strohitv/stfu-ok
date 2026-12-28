package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import javafx.scene.control.Tooltip
import javafx.scene.layout.VBox
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/** AC3 P4, P5: a loaded view's labels are tied to the fields they name, and its tooltips become help. */
class AccessibleViewsTest {
    @Test
    fun aLabelIsTiedToTheFieldItNamesAlsoWhenTheFieldComesLaterOrInsideATab() {
        val tied = FxThread.run {
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val field = TextField().apply { id = "title" }
            AccessibleViews.prepare(VBox(label, TabPane(Tab("Allgemein", TitledPane("Gruppe", VBox(field))))))
            label.labelFor to field
        }

        assertSame(tied.second, tied.first)
    }

    /** A component prepares its own view first; the view around it, with the same ids in other parts, keeps that tie. */
    @Test
    fun aLabelTiedInsideAComponentKeepsItsField() {
        val tied = FxThread.run {
            val own = TextField().apply { id = "title" }
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val component = VBox(label, own).also(AccessibleViews::prepare)
            AccessibleViews.prepare(VBox(component, TextField().apply { id = "title" }))
            label.labelFor to own
        }

        assertSame(tied.second, tied.first)
    }

    /** A prepared component is a scope of its own: the view's label finds the view's field, not the component's. */
    @Test
    fun aViewsLabelFindsTheViewsFieldNotOneOfTheSameIdInsideAComponent() {
        val tied = FxThread.run {
            val component = VBox(TextField().apply { id = "title" }).also(AccessibleViews::prepare)
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val own = TextField().apply { id = "title" }
            AccessibleViews.prepare(VBox(label, own, component))
            label.labelFor to own
        }

        assertSame(tied.second, tied.first)
    }

    @Test
    fun aLabelForAFieldThatIsNotThereFailsAtOnce() {
        val failure = FxThread.run {
            assertFailsWith<IllegalStateException> { AccessibleViews.prepare(VBox(Label("Titel:").apply { properties["labelFor"] = "missing" })) }
        }

        assertEquals("Label \"Titel:\" names no node with the id missing", failure.message)
    }

    @Test
    fun theTooltipsBecomeHelp() {
        val help = FxThread.run {
            val button = Button("+").apply { tooltip = Tooltip("Hinzufügen") }
            AccessibleViews.prepare(VBox(button))
            button.accessibleHelp
        }

        assertEquals("Hinzufügen", help)
    }

    /**
     * AC5 K2: JavaFX's button for a menu in the menu bar does not give its text to a screen reader, so F10 read only
     * "Menu item". The menu bar's skin comes after the view is prepared, when the window is shown.
     */
    @Test
    fun aMenuInTheMenuBarIsReadByItsText() {
        val names = FxThread.run {
            val bar = MenuBar(Menu("Datei"), Menu("Hilfe / Support"))
            val root = VBox(bar).also(AccessibleViews::prepare)
            Scene(root).also { root.applyCss() }
            bar.lookupAll(".menu").map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) }
        }

        assertEquals(listOf<Any?>("Datei", "Hilfe / Support"), names)
    }
}
