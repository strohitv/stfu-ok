package ink.stroh.stfuok.keys

import javafx.beans.binding.StringBinding
import javafx.scene.AccessibleAttribute
import javafx.scene.control.CheckBox
import javafx.scene.control.cell.CheckBoxTableCell

/**
 * DEC Q396 a: a table's tick, which has no text of its own; Windows gives a row's first cell the focus, so the tick is
 * read by its row (the texts of its cells, [CellsNamedRow]) and its check box gives the state. Bound to its column's
 * value, as CheckBoxTableCell.forTableColumn.
 */
class RowNamedCheckBoxCell<S> : CheckBoxTableCell<S, Boolean>() {
    /**
     * BUG6 (DEC "Answers to the BUG6 questions", Q405 a): Tab can give the focus to the check box itself, so it is named
     * by its row too. Read when asked, after the row's other cells have their texts.
     */
    private val rowName = object : StringBinding() {
        override fun computeValue(): String? = if (this@RowNamedCheckBoxCell.isEmpty) null else tableRow?.queryAccessibleAttribute(AccessibleAttribute.TEXT) as? String
    }

    override fun updateItem(item: Boolean?, empty: Boolean) {
        super.updateItem(item, empty)
        (graphic as? CheckBox)?.accessibleTextProperty()?.takeUnless { it.isBound }?.bind(rowName)
        rowName.invalidate()
    }

    override fun queryAccessibleAttribute(attribute: AccessibleAttribute, vararg parameters: Any?): Any? =
        if (attribute == AccessibleAttribute.TEXT && accessibleText.isNullOrBlank() && !isEmpty) {
            tableRow?.queryAccessibleAttribute(AccessibleAttribute.TEXT)
        } else {
            super.queryAccessibleAttribute(attribute, *parameters)
        }
}
