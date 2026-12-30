package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.Scene
import javafx.scene.control.ContextMenu
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
import javafx.event.Event
import javafx.scene.input.KeyCode
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals

/** BUG3a (DEC Q382 b): the main window's F10 opens the first menu and leads a screen reader into it. */
class FirstMenuTest {
    init {
        // The lead-in one pulse later, so that the next FxThread.run sees it (in the app: 150 ms later, for Windows).
        AccessibleViews.leadInLater = javafx.application.Platform::runLater
    }

    /** BUG3a test 6: without a focused entry Windows got no focus event, so Narrator could not read into the menu. */
    @Test
    fun theFirstMenuOpensWithTheFocusOnItsFirstEntry() {
        val bar = FxThread.run { MenuBar(Menu("Datei", null, MenuItem("Einstellungen..."), MenuItem("Beenden")), Menu("Kanal")) }
        val stage = FxThread.run { Stage().apply { scene = Scene(VBox(bar)); show() } }
        try {
            FxThread.run { FirstMenu.open(bar) }
            // The focus comes one pulse later (on Windows a focus change in the same pulse is lost); the next run waits for it.
            val focused = FxThread.run { focusedEntry() }

            assertEquals("Einstellungen...", focused)
        } finally {
            FxThread.run {
                bar.menus.forEach(Menu::hide)
                stage.close()
            }
        }
    }

    /** BUG3a test 7 (DEC Q384 a): as the arrow key Down: a separator is skipped, a disabled entry is not. */
    @Test
    fun aSeparatorIsSkippedButADisabledEntryIsNot() {
        val bar = FxThread.run {
            MenuBar(Menu("Datei", null, SeparatorMenuItem(), MenuItem("Gesperrt").apply { isDisable = true }, MenuItem("Beenden")))
        }
        val stage = FxThread.run { Stage().apply { scene = Scene(VBox(bar)); show() } }
        try {
            FxThread.run { FirstMenu.open(bar) }
            val focused = FxThread.run { focusedEntry() }

            assertEquals("Gesperrt", focused)
        } finally {
            FxThread.run {
                bar.menus.forEach(Menu::hide)
                stage.close()
            }
        }
    }

    /**
     * BUG3a, DEC Q383 a (Windows test 10): the arrow key right opens the next menu with no entry focused, so Windows
     * was told nothing; one pulse later its first entry has the focus.
     */
    @Test
    fun theArrowKeyRightLeadsIntoTheNextMenu() {
        val bar = FxThread.run {
            MenuBar(Menu("Datei", null, MenuItem("Einstellungen...")), Menu("Kanal", null, MenuItem("Kanal öffnen")))
        }
        val stage = FxThread.run { Stage().apply { scene = Scene(VBox(bar).also(AccessibleViews::prepare)); show() } }
        try {
            FxThread.run { FirstMenu.open(bar) }
            FxThread.run { Keys.press(stage.scene.root, KeyCode.RIGHT) }
            val shown = FxThread.run { bar.menus.filter { it.isShowing }.map { it.text } to focusedEntry() }

            assertEquals(listOf("Kanal") to "Kanal öffnen", shown)
        } finally {
            FxThread.run {
                bar.menus.forEach(Menu::hide)
                stage.close()
            }
        }
    }

    /**
     * BUG3a, DEC Q383 a (Windows test 12): the arrow key right on a sub menu focuses its first entry in the pulse it
     * opens, which never reached Windows; one pulse later the focus moves to that entry again.
     */
    @Test
    fun aSubMenuOpenedByTheArrowKeyRightGetsItsFocusAgainOnePulseLater() {
        val bar = FxThread.run {
            MenuBar(Menu("Datei", null, MenuItem("Einstellungen..."), Menu("Mailversand", null, MenuItem("Anmelden"), MenuItem("Abmelden"))))
        }
        val stage = FxThread.run { Stage().apply { scene = Scene(VBox(bar).also(AccessibleViews::prepare)); show() } }
        val later = mutableListOf<Any?>()
        try {
            FxThread.run { FirstMenu.open(bar) }
            FxThread.run {
                listOf(KeyCode.DOWN, KeyCode.RIGHT).forEach { Keys.press(openPopup().skin.node, it) }
                openPopup().scene.focusOwnerProperty().addListener { _, _, owner ->
                    later += owner?.queryAccessibleAttribute(AccessibleAttribute.TEXT)
                }
            }
            val focused = FxThread.run { focusedEntry() }

            assertEquals("Anmelden", focused)
            assertEquals("Anmelden", later.lastOrNull(), "focus changes after the opening pulse: $later")
        } finally {
            FxThread.run {
                bar.menus.forEach(Menu::hide)
                stage.close()
            }
        }
    }

    /** BUG3a, DEC Q383 a: a menu opened with the mouse is not changed: no entry gets the focus. */
    @Test
    fun aMenuOpenedWithTheMouseGetsNoFocusedEntry() {
        val bar = FxThread.run { MenuBar(Menu("Datei", null, MenuItem("Einstellungen..."))) }
        val stage = FxThread.run { Stage().apply { scene = Scene(VBox(bar).also(AccessibleViews::prepare)); show() } }
        try {
            FxThread.run { Keys.press(stage.scene.root, KeyCode.A) }
            FxThread.run {
                val button = bar.lookup(".menu")
                Event.fireEvent(button, mouse(MouseEvent.MOUSE_PRESSED))
                Event.fireEvent(button, mouse(MouseEvent.MOUSE_RELEASED))
            }
            val shown = FxThread.run { bar.menus.filter { it.isShowing }.map { it.text } to focusedEntry() }

            assertEquals(listOf("Datei") to null, shown)
        } finally {
            FxThread.run {
                bar.menus.forEach(Menu::hide)
                stage.close()
            }
        }
    }

    private fun mouse(type: javafx.event.EventType<MouseEvent>) = MouseEvent(
        type, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1,
        false, false, false, false, type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null,
    )

    private fun openPopup(): ContextMenu = Window.getWindows().filterIsInstance<ContextMenu>().last { it.isShowing }

    /** What a screen reader gets as the text of the focused node of the open popup. */
    private fun focusedEntry(): Any? = Window.getWindows().filterIsInstance<ContextMenu>().last { it.isShowing }
        .scene.focusOwner?.queryAccessibleAttribute(AccessibleAttribute.TEXT)
}
