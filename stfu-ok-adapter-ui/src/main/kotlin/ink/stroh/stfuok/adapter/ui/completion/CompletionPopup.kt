package ink.stroh.stfuok.adapter.ui.completion

import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Popup

/**
 * The completion list next to an editor (owner request, DEC X1, Q233-Q236): Ctrl+Space opens it, two typed letters
 * open it by themselves, Enter or Tab insert, Esc closes, Up and Down move; it closes when nothing matches. With
 * [codeBlocksOnly] it works only inside <<< ... >>>. JavaFX thread only.
 */
class CompletionPopup private constructor(
    private val target: CompletionTarget,
    private val completion: ScriptCompletion,
    private val fields: () -> List<String>,
    private val codeBlocksOnly: Boolean,
) {
    private val list = ListView<Completion>().apply {
        prefWidth = 320.0
        prefHeight = 200.0
        isFocusTraversable = false
        setCellFactory {
            object : ListCell<Completion>() {
                override fun updateItem(item: Completion?, empty: Boolean) {
                    super.updateItem(item, empty)
                    text = if (empty) null else item?.label
                }
            }
        }
        setOnMouseClicked { if (it.clickCount == 2) accept() }
    }
    private val popup = Popup().apply {
        content += list
        isAutoHide = true
    }

    val isShowing: Boolean get() = popup.isShowing

    /** The labels shown now. */
    fun labels(): List<String> = list.items.map { it.label }

    /** Ctrl+Space: shows what completes the word before the caret. */
    fun open() {
        val shown = proposals()
        if (shown.isEmpty()) return close()
        list.items.setAll(shown)
        list.selectionModel.select(0)
        val anchor = target.anchor() ?: return
        val window = target.node.scene?.window ?: return
        if (!popup.isShowing) popup.show(window, anchor.x, anchor.y)
    }

    /** After the text changed by typing: opens with two letters typed, follows while open. */
    fun textTyped() {
        val prefix = prefix() ?: return close()
        if (popup.isShowing || prefix.length >= 2) open()
    }

    fun close() = popup.hide()

    private fun accept() {
        val chosen = list.selectionModel.selectedItem ?: return close()
        val (text, caret) = completion.accept(target.text, target.caret, chosen)
        close()
        target.replace(text, caret)
    }

    private fun move(by: Int) {
        val index = (list.selectionModel.selectedIndex + by).coerceIn(0, list.items.lastIndex)
        list.selectionModel.select(index)
        list.scrollTo(index)
    }

    private fun prefix(): String? =
        if (codeBlocksOnly && !ScriptCompletion.inCodeBlock(target.text, target.caret)) null else completion.prefixAt(target.text, target.caret)

    private fun proposals(): List<Completion> =
        if (prefix() == null) emptyList() else completion.candidates(target.text, target.caret, fields())

    private fun onKey(event: KeyEvent) {
        when {
            event.code == KeyCode.SPACE && event.isShortcutDown || event.code == KeyCode.SPACE && event.isControlDown -> open()
            !popup.isShowing -> return
            event.code == KeyCode.ENTER || event.code == KeyCode.TAB -> accept()
            event.code == KeyCode.ESCAPE -> close()
            event.code == KeyCode.DOWN -> move(1)
            event.code == KeyCode.UP -> move(-1)
            else -> return
        }
        event.consume()
    }

    companion object {
        /** Puts a completion list on [target]; typing letters is followed through its text. */
        fun install(target: CompletionTarget, completion: ScriptCompletion, fields: () -> List<String>, codeBlocksOnly: Boolean): CompletionPopup =
            CompletionPopup(target, completion, fields, codeBlocksOnly).also { popup ->
                target.node.addEventFilter(KeyEvent.KEY_PRESSED, popup::onKey)
                target.node.addEventHandler(KeyEvent.KEY_TYPED) { event ->
                    if (event.character.firstOrNull()?.let { it.isLetterOrDigit() || it == '_' } == true) javafx.application.Platform.runLater(popup::textTyped)
                    else popup.close()
                }
            }
    }
}
