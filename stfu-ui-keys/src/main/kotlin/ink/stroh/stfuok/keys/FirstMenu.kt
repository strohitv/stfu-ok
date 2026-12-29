package ink.stroh.stfuok.keys

import javafx.application.Platform
import javafx.event.Event
import javafx.scene.control.ContextMenu
import javafx.scene.control.MenuBar
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Window

/**
 * F10 of the main window (DEC Q262 a): opens the first menu. BUG3a (DEC Q382 b): and puts the focus on the entry the
 * arrow key Down reaches, so a screen reader is told where the focus is (without it Windows got no focus event and
 * Narrator said only "Menu"). The Down comes one pulse after the menu opens: a focus change in the same pulse never
 * reached Windows (MenuNamesWindowsIT, docs/test-lists/BUG3a.md). JavaFX thread only.
 */
object FirstMenu {
    fun open(bar: MenuBar) {
        val menu = bar.menus.firstOrNull() ?: return
        menu.show()
        val popup = Window.getWindows().filterIsInstance<ContextMenu>()
            .firstOrNull { it.isShowing && it.items.firstOrNull()?.parentMenu === menu } ?: return
        Platform.runLater {
            val node = popup.skin?.node ?: return@runLater
            if (popup.isShowing) Event.fireEvent(node, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false))
        }
    }
}
