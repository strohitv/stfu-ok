package ink.stroh.stfuok.adapter.ui.keys

import javafx.event.EventHandler
import javafx.scene.Scene
import javafx.scene.control.Spinner
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent

/**
 * DEC Q261 a: Esc in a text field only leaves the field (the focus goes to the window); the next Esc does what Esc
 * does in that window. So far the main window's only text field, the editable Spinner of the speed limit (it keeps the
 * focus and hands the keys to its own field); KB3 adds the text fields of the other windows.
 */
object EscapeLeavesTextFields {
    private val leave = EventHandler<KeyEvent> { event ->
        val scene = (event.source as? Scene) ?: return@EventHandler
        val owner = scene.focusOwner
        val typing = owner is Spinner<*> && owner.isEditable
        if (event.code == KeyCode.ESCAPE && typing) {
            scene.root.requestFocus()
            event.consume()
        }
    }

    fun install(scene: Scene) = scene.addEventFilter(KeyEvent.KEY_PRESSED, leave)

    fun uninstall(scene: Scene) = scene.removeEventFilter(KeyEvent.KEY_PRESSED, leave)
}
