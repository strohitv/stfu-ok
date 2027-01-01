package ink.stroh.stfuok.adapter.ui.completion

import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.control.TextInputControl
import org.fxmisc.richtext.CodeArea

/** The editor a completion popup works on: its text, caret and where the list shows (screen coordinates). */
interface CompletionTarget {
    val node: Node
    val text: String
    val caret: Int
    fun replace(text: String, caret: Int)
    fun anchor(): Point2D?
}

/** A TextField or TextArea (the template text fields). */
class TextInputTarget(private val control: TextInputControl) : CompletionTarget {
    override val node: Node get() = control
    override val text: String get() = control.text.orEmpty()
    override val caret: Int get() = control.caretPosition

    override fun replace(text: String, caret: Int) {
        control.text = text
        control.positionCaret(caret)
    }

    override fun anchor(): Point2D? = control.localToScreen(0.0, control.height)
}

/** The script editor (RichTextFX CodeArea). */
class CodeAreaTarget(private val area: CodeArea) : CompletionTarget {
    override val node: Node get() = area
    override val text: String get() = area.text
    override val caret: Int get() = area.caretPosition

    override fun replace(text: String, caret: Int) {
        area.replaceText(text)
        area.moveTo(caret)
    }

    override fun anchor(): Point2D? = area.caretBounds.map { Point2D(it.minX, it.maxY) }.orElse(area.localToScreen(0.0, 0.0))
}
