package ink.stroh.stfuok.keys

import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.ButtonBase
import javafx.scene.control.ComboBoxBase
import javafx.scene.control.Label
import javafx.scene.control.Labeled
import javafx.scene.control.ListView
import javafx.scene.control.Spinner
import javafx.scene.control.TabPane
import javafx.scene.control.TableView
import javafx.scene.control.TextInputControl
import javafx.scene.control.TreeTableView
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.layout.Region
import javafx.scene.paint.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Test tool (AC2, docs/analysis/16-accessibility.md): lists what a screen reader or a weak eye would miss in a view that
 * has its skins and its layout. A finding is a control without a spoken name (WCAG 1.1.1, 4.1.2: a button whose text
 * has no letter, an image, both without `accessibleText`), a field without a label (1.3.1: no Label points to it with
 * `labelFor`), a list or table without `accessibleText` (DEC Q396 a), text under 4.5:1 against its background (1.4.3, text in a plain colour on a plain colour), a button
 * narrower than 24 or lower than 22 pixels (2.5.8, see below). Tooltips do not count as names: screen readers do not always read them.
 * AC3: a tooltip that is not the control's `accessibleHelp` (P5); an image with the property decorative="true" needs no name (P3).
 * AC4: a field's border, a box or a focus ring under 3:1 (1.4.11), a text cut with "..." (1.4.4, 1.4.10).
 */
object AccessibilityAudit {
    enum class Kind { NO_NAME, NO_LABEL, NO_HELP, LOW_CONTRAST, LOW_UI_CONTRAST, CUT_TEXT, SMALL_TARGET }

    data class Finding(val kind: Kind, val node: String, val detail: String = "")

    /** The window background of JavaFX's Modena style, where no part of the view paints one. */
    private val WINDOW = Color.web("#f4f4f4")

    fun audit(root: Parent): List<Finding> {
        val nodes = nodes(root)
        val labelled = nodes.filterIsInstance<Label>().mapNotNull { it.labelFor }.toSet()
        return nodes.flatMap { node -> findings(node, labelled) }.sortedBy { it.kind.ordinal }
    }

    // AC5 K1: a single letter ("x", "T") is read as that letter, so it is no name either.
    private fun findings(node: Node, labelled: Set<Node>): List<Finding> = buildList {
        val named = !node.accessibleText.isNullOrBlank()
        if (node is ButtonBase && !named && node.text.orEmpty().count { it.isLetter() } < 2) add(Finding(Kind.NO_NAME, name(node), "text \"${node.text.orEmpty()}\""))
        if (node is ImageView && !named && node.properties["decorative"] != "true") add(Finding(Kind.NO_NAME, name(node), "image"))
        // DEC Q396 a: JavaFX on Windows names a list or table only by its own accessibleText, never by a tied label.
        val list = node is ListView<*> || node is TableView<*> || node is TreeView<*> || node is TreeTableView<*>
        if (list && !named && !insideAField(node)) add(Finding(Kind.NO_NAME, name(node), "list"))
        val field = node is TextInputControl || node is ComboBoxBase<*> || node is Spinner<*>
        if (field && !named && node !in labelled && !insideAField(node)) add(Finding(Kind.NO_LABEL, name(node)))
        // AC3 P5: the explanation a mouse user sees in the tooltip is the control's help for a screen reader.
        val tip = (node as? javafx.scene.control.Control)?.tooltip?.text
        if (!tip.isNullOrBlank() && node.accessibleHelp != tip) add(Finding(Kind.NO_HELP, name(node), "tooltip \"$tip\""))
        if (node is Labeled && node !is ButtonBase && !node.text.isNullOrBlank()) {
            val text = node.textFill as? Color
            val background = background(node)
            if (text != null && background != null) {
                val ratio = contrast(text, background)
                if (ratio < 4.5) add(Finding(Kind.LOW_CONTRAST, name(node), "%.1f:1".format(ratio)))
            }
        }
        // AC4 P2 (1.4.11): a field's border, a check box's or radio button's box and the focus ring at least 3:1.
        uiParts(node).forEach { (what, paint) ->
            val behind = background(node.parent ?: node)
            val ratio = behind?.let { back -> colours(paint).minOfOrNull { contrast(it, back) } }
            if (ratio != null && ratio < 3.0) add(Finding(Kind.LOW_UI_CONTRAST, name(node), "%s %.1f:1".format(what, ratio)))
        }
        // AC4 P4 (1.4.4, 1.4.10): a shown text that does not fit and is cut with "..." (a hidden row has no room and shows nothing).
        if (node is Labeled && !node.text.isNullOrBlank() && generateSequence(node as Node?) { it.parent }.all { it.isVisible }) {
            val shown = (node.lookup(".text") as? javafx.scene.text.Text)?.text
            if (shown != null && shown != node.text && shown.endsWith(node.ellipsisString)) add(Finding(Kind.CUT_TEXT, name(node), "\"$shown\""))
        }
        // 2.5.8 lets a smaller target pass with enough space around it: Modena's buttons are 23 high with their gaps,
        // so a button counts as small when it is narrower than 24 or lower than 22. A check box's, a radio button's and a
        // link's text belongs to its target, which is then one text line high by design.
        val textTarget = node is javafx.scene.control.CheckBox || node is javafx.scene.control.RadioButton || node is javafx.scene.control.Hyperlink
        if (node is ButtonBase && !textTarget && node.isVisible && (node.width in 0.1..23.9 || node.height in 0.1..21.9)) {
            add(Finding(Kind.SMALL_TARGET, name(node), "%.0f x %.0f".format(node.width, node.height)))
        }
    }

    /**
     * The parts of [node] that show a control's edge, as Modena paints them: a text field's border (its first fill) or,
     * focused, its focus ring; a combo box's outer border; a check box's and a radio button's box. Empty for others.
     */
    private fun uiParts(node: Node): List<Pair<String, javafx.scene.paint.Paint>> {
        val focused = node.isFocused
        fun fill(region: Region?, index: Int) = region?.background?.fills?.getOrNull(index)?.fill
        val parts = when (node) {
            is TextInputControl -> if (insideAField(node)) emptyList() else listOf((if (focused) "focus" else "border") to fill(node, 0))
            is ComboBoxBase<*> -> listOf((if (focused) "focus" else "border") to fill(node, if (focused) 0 else 1))
            is javafx.scene.control.CheckBox -> listOf((if (focused) "focus" else "box") to fill(node.lookup(".box") as? Region, if (focused) 0 else 1))
            is javafx.scene.control.RadioButton -> listOf((if (focused) "focus" else "box") to fill(node.lookup(".radio") as? Region, if (focused) 0 else 1))
            is ButtonBase -> if (focused) listOf("focus" to fill(node, 0)) else emptyList()
            else -> emptyList()
        }
        return parts.mapNotNull { (what, paint) -> paint?.let { what to it } }
    }

    /** The colours a [paint] shows: a plain colour, or the stops of a gradient. */
    private fun colours(paint: javafx.scene.paint.Paint): List<Color> = when (paint) {
        is Color -> listOf(paint).filter { it.opacity > 0.0 }
        is javafx.scene.paint.LinearGradient -> paint.stops.map { it.color }
        is javafx.scene.paint.RadialGradient -> paint.stops.map { it.color }
        else -> emptyList()
    }

    /** The parts of a Spinner or ComboBox (its own text field) are named by it. */
    private fun insideAField(node: Node) = generateSequence(node.parent) { it.parent }.any { it is Spinner<*> || it is ComboBoxBase<*> }

    /** The plain colour behind [node]: the nearest one that paints a plain colour, else Modena's window. */
    private fun background(node: Node): Color? {
        generateSequence(node as Node?) { it.parent }.filterIsInstance<Region>().forEach { region ->
            val fill = region.background?.fills?.lastOrNull()?.fill ?: return@forEach
            return (fill as? Color)?.takeIf { it.opacity > 0.0 }
        }
        return WINDOW
    }

    /** WCAG relative luminance contrast. */
    fun contrast(a: Color, b: Color): Double {
        fun channel(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        fun luminance(c: Color) = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
        val (light, dark) = luminance(a).let { la -> luminance(b).let { lb -> max(la, lb) to min(la, lb) } }
        return (light + 0.05) / (dark + 0.05)
    }

    private fun name(node: Node): String = node.id ?: "${node.javaClass.simpleName}(${(node as? Labeled)?.text.orEmpty()})"

    /** Every node, with the content of every tab, shown or not. */
    fun nodes(node: Node): List<Node> = listOf(node) +
        ((node as? TabPane)?.tabs?.mapNotNull { it.content }?.flatMap(::nodes) ?: ((node as? Parent)?.childrenUnmodifiable?.flatMap(::nodes) ?: emptyList()))
}
