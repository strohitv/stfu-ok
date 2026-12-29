package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.Scene
import javafx.scene.control.ContextMenu
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals

/** BUG3a (DEC Q382 b): the main window's F10 opens the first menu and leads a screen reader into it. */
class FirstMenuTest {
    /** BUG3a test 6: without a focused entry Windows got no focus event, so Narrator could not read into the menu. */
    @Test
    fun theFirstMenuOpensWithTheFocusOnItsFirstEntry() {
        val focused = FxThread.run {
            val bar = MenuBar(Menu("Datei", null, MenuItem("Einstellungen..."), MenuItem("Beenden")), Menu("Kanal"))
            withShown(bar) {
                FirstMenu.open(bar)
                focusedEntry()
            }
        }

        assertEquals("Einstellungen...", focused)
    }

    private fun <T> withShown(bar: MenuBar, block: () -> T): T {
        val stage = Stage().apply { scene = Scene(VBox(bar)); show() }
        try {
            return block()
        } finally {
            bar.menus.forEach(Menu::hide)
            stage.close()
        }
    }

    /** What a screen reader gets as the text of the focused node of the open popup. */
    private fun focusedEntry(): Any? = Window.getWindows().filterIsInstance<ContextMenu>().last { it.isShowing }
        .scene.focusOwner?.queryAccessibleAttribute(AccessibleAttribute.TEXT)
}
