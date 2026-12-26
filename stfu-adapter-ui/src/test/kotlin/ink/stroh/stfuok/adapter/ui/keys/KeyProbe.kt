package ink.stroh.stfuok.adapter.ui.keys

import javafx.event.ActionEvent
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.ButtonBase
import javafx.scene.control.Labeled
import javafx.scene.input.KeyCode

/** Test helper (KB3): presses keys in a shown window and tells which button each key fired. */
object KeyProbe {
    /** A key; [shortcut] adds the platform's shortcut key; [on] is the id of the node that gets the focus first. */
    data class Press(val code: KeyCode, val shortcut: Boolean = false, val on: String? = null)

    fun key(code: KeyCode, on: String? = null) = Press(code, false, on)

    fun shortcut(code: KeyCode, on: String? = null) = Press(code, true, on)

    /**
     * Presses each key in [scene] and returns, per key, the buttons it fired (fx:id, else the text), "-" for none. The
     * buttons only record: their own actions do not run, so the window stays as it is.
     */
    fun fired(scene: Scene, vararg presses: Press): List<String> {
        val fired = mutableListOf<String>()
        buttons(scene.root).forEach { button ->
            button.addEventFilter(ActionEvent.ACTION) { event ->
                fired += button.id ?: (button as? Labeled)?.text ?: "?"
                event.consume()
            }
        }
        return presses.map { press ->
            fired.clear()
            val target: Node = press.on?.let { id -> scene.lookup("#$id").also { it.requestFocus() } } ?: scene.focusOwner ?: scene.root
            Keys.press(target, press.code, shortcut = press.shortcut)
            fired.joinToString("+").ifEmpty { "-" }
        }
    }

    private fun buttons(node: Node): List<ButtonBase> =
        (if (node is ButtonBase) listOf(node) else emptyList()) + ((node as? Parent)?.childrenUnmodifiable?.flatMap(::buttons) ?: emptyList())
}
