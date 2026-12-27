package ink.stroh.stfuok.keys

import javafx.collections.FXCollections
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.DialogPane
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.layout.HBox
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/** AC4 test 8, P4 (WCAG 1.4.4, 1.4.10): a window's content scrolls instead of being cut when the window is too small. */
class ReflowTest {
    @Test
    fun aWindowsContentIsPutIntoAScrollPaneAlsoANewContentAfterALanguageSwitch() {
        val roots = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            Reflow.install(windows)
            val first = StackPane()
            val stage = Stage().apply { scene = Scene(first) }
            windows += stage
            val wrapped = stage.scene.root
            val second = StackPane()
            stage.scene.root = second
            listOf(wrapped, (wrapped as ScrollPane).content, stage.scene.root, (stage.scene.root as ScrollPane).content, first, second)
        }

        assertIs<ScrollPane>(roots[0])
        assertSame(roots[4], roots[1])
        assertIs<ScrollPane>(roots[2])
        assertSame(roots[5], roots[3])
    }

    @Test
    fun aDialogIsLeftAlone() {
        val root = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            Reflow.install(windows)
            val stage = Stage().apply { scene = Scene(DialogPane()) }
            windows += stage
            stage.scene.root
        }

        assertIs<DialogPane>(root)
    }

    @Test
    fun aSmallWindowScrollsItsContentInsteadOfCuttingItsText() {
        val cut = FxThread.run {
            val text = Label("Ein Text, der in einem kleinen Fenster nicht ganz passt")
            val root = Reflow.wrap(HBox(text))
            Scene(root, 120.0, 60.0)
            root.applyCss()
            root.layout()
            AccessibilityAudit.audit(root).filter { it.kind == AccessibilityAudit.Kind.CUT_TEXT }
        }

        assertEquals(emptyList(), cut)
    }

    /** AC4 test 9: in a window of the program a focused control that is out of sight is scrolled into view. */
    @Test
    fun aWindowKeepsItsFocusedControlInView() {
        val shown = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            Reflow.install(windows)
            val fields = (1..30).map { javafx.scene.control.TextField("Feld $it") }
            val stage = Stage().apply { scene = Scene(javafx.scene.layout.VBox(*fields.toTypedArray()), 300.0, 150.0) }
            windows += stage
            stage.show()
            stage.scene.root.applyCss()
            stage.scene.root.layout()
            fields.last().requestFocus()
            stage.scene.root.layout()
            val pane = stage.scene.root as ScrollPane
            val bounds = fields.last().localToScene(fields.last().layoutBounds)
            (bounds.maxY <= pane.localToScene(pane.layoutBounds).maxY + 0.5).also { stage.hide() }
        }

        assertEquals(true, shown)
    }
}
