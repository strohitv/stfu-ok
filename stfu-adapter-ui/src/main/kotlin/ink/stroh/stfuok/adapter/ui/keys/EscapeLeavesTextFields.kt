package ink.stroh.stfuok.adapter.ui.keys

import javafx.event.EventHandler
import javafx.scene.Scene
import javafx.scene.control.ComboBoxBase
import javafx.scene.control.Spinner
import javafx.scene.control.TextInputControl
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent

/**
 * DEC Q261 a: Esc in a text field only leaves the field (the focus goes to the window); the next Esc does what Esc
 * does in that window. Text fields are TextField, PasswordField, TextArea, and the editable Spinner and ComboBox (they
 * keep the focus and hand the keys to their own field). A popup (a combo box's list) closes first, as it is a window
 * of its own.
 */
object EscapeLeavesTextFields {
    private val leave = EventHandler<KeyEvent> { event ->
        val scene = (event.source as? Scene) ?: return@EventHandler
        val owner = scene.focusOwner
        val typing = owner is TextInputControl || (owner is Spinner<*> && owner.isEditable) || (owner is ComboBoxBase<*> && owner.isEditable)
        if (event.code == KeyCode.ESCAPE && typing) {
            scene.root.requestFocus()
            event.consume()
        }
    }

    fun install(scene: Scene) = scene.addEventFilter(KeyEvent.KEY_PRESSED, leave)

    fun uninstall(scene: Scene) = scene.removeEventFilter(KeyEvent.KEY_PRESSED, leave)
}
