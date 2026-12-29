package ink.stroh.stfuok.keys

import javafx.scene.control.MenuBar

/**
 * F10 of the main window (DEC Q262 a): opens the first menu. BUG3a (DEC Q382 b): opened as by the keyboard, so that
 * [AccessibleViews] puts the focus on the entry the arrow key Down reaches one pulse later and a screen reader is told
 * where the focus is (without it Windows got no focus event and Narrator said only "Menu"). JavaFX thread only.
 */
object FirstMenu {
    fun open(bar: MenuBar) {
        AccessibleViews.openingByKeyboard()
        bar.menus.firstOrNull()?.show()
    }
}
