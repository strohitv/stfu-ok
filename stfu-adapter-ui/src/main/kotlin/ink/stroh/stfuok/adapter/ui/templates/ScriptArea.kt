package ink.stroh.stfuok.adapter.ui.templates

import javafx.beans.property.StringProperty
import org.fxmisc.richtext.CodeArea
import org.fxmisc.richtext.LineNumberFactory

/**
 * The script editor (DEC QL16, Q172): a RichTextFX CodeArea with line numbers and Kotlin highlighting
 * ([KotlinHighlighting], styles in script-editor.css). Usable in FXML; [bind] keeps it and a text property in sync.
 */
class ScriptArea : CodeArea() {
    private var syncing = false

    init {
        paragraphGraphicFactory = LineNumberFactory.get(this)
        styleClass += "script-area"
        stylesheets += ScriptArea::class.java.getResource("/ui/components/script-editor.css")!!.toExternalForm()
        textProperty().addListener { _, _, text -> setStyleSpans(0, KotlinHighlighting.spans(text)) }
    }

    /** Shows [text] and writes every edit back; a change of [text] replaces the shown one. JavaFX thread only. */
    fun bind(text: StringProperty) {
        show(text.get())
        text.addListener { _, _, value -> if (!syncing && value != this.text) show(value ?: "") }
        textProperty().addListener { _, _, value -> if (!syncing && value != text.get()) synced { text.set(value) } }
    }

    private fun show(value: String) = synced { replaceText(value) }

    private fun synced(block: () -> Unit) {
        syncing = true
        try {
            block()
        } finally {
            syncing = false
        }
    }
}
