package ink.stroh.stfuok.keys

import javafx.event.EventHandler
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.ComboBoxBase
import javafx.scene.control.Spinner
import javafx.scene.control.TextInputControl
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.PopupWindow
import javafx.stage.Window

/**
 * DEC Q261 a: Esc in a text field only leaves the field (the focus goes to the window); the next Esc does what Esc
 * does in that window. Text fields are TextField, PasswordField, TextArea, and the editable Spinner and ComboBox (they
 * keep the focus and hand the keys to their own field) and the script editors. A popup closes first: a combo box's
 * list is a window of its own, and the script completion leaves the focus in the editor.
 */
object EscapeLeavesTextFields {
    private val leave = EventHandler<KeyEvent> { event ->
        val scene = (event.source as? Scene) ?: return@EventHandler
        if (event.code == KeyCode.ESCAPE && isTextField(scene.focusOwner) && !popupOpen(scene)) {
            scene.root.requestFocus()
            event.consume()
        }
    }

    /** A field the user types into: also an editable Spinner or ComboBox, which hand the keys to their own field. */
    fun isTextField(node: Node?): Boolean = node is TextInputControl || node?.styleClass?.contains(STYLED_TEXT_AREA) == true ||
        (node is Spinner<*> && node.isEditable) || (node is ComboBoxBase<*> && node.isEditable)

    /** A popup of the window that keeps the focus in the field, like the script completion, closes on Esc first (KB3 PC4). */
    private fun popupOpen(scene: Scene): Boolean =
        Window.getWindows().any { it is PopupWindow && it !is Tooltip && it.isShowing && it.ownerWindow === scene.window }

    /** The style class of RichTextFX's text areas (the script editors), so this module needs no RichTextFX. */
    private const val STYLED_TEXT_AREA = "styled-text-area"

    fun install(scene: Scene) = scene.addEventFilter(KeyEvent.KEY_PRESSED, leave)

    fun uninstall(scene: Scene) = scene.removeEventFilter(KeyEvent.KEY_PRESSED, leave)
}
