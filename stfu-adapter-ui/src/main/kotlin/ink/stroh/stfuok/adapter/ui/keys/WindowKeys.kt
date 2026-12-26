package ink.stroh.stfuok.adapter.ui.keys

import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.ButtonBase
import javafx.scene.input.KeyCombination
import java.util.ResourceBundle

/**
 * The keys of a window (KB3 P2, P3): a button's shortcut is written in its FXML as `<properties shortcut="Shortcut+S"/>`
 * and fires the button while it is enabled and shown (a button on a tab that is not shown does not fire, DEC Q337 a).
 */
object WindowKeys {
    const val SHORTCUT = "shortcut"

    fun install(scene: Scene, texts: ResourceBundle, os: String = System.getProperty("os.name")) {
        buttons(scene.root).forEach { button ->
            keys(button).forEach { key -> scene.accelerators[key] = Runnable { if (!button.isDisabled && shown(button)) button.fire() } }
        }
    }

    /** The keys of [button], several separated by commas ("Shortcut+R, F5"). */
    fun keys(button: ButtonBase): List<KeyCombination> =
        (button.properties[SHORTCUT] as String).split(',').map { KeyCombination.valueOf(it.trim()) }

    private fun buttons(node: Node): List<ButtonBase> =
        (if (node is ButtonBase && node.properties[SHORTCUT] is String) listOf(node) else emptyList()) +
            ((node as? Parent)?.childrenUnmodifiable?.flatMap(::buttons) ?: emptyList())

    /** Visible up to the scene's root; the content of a tab that is not shown is invisible. */
    private fun shown(node: Node): Boolean = generateSequence(node) { it.parent }.all { it.isVisible }
}
