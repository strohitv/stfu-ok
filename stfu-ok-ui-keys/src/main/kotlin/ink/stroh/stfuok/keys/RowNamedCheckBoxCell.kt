package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.control.cell.CheckBoxTableCell

/**
 * DEC Q396 a: a table's tick, which has no text of its own; Windows gives a row's first cell the focus, so the tick is
 * read by its row (the texts of its cells, [CellsNamedRow]) and its check box gives the state. Bound to its column's
 * value, as CheckBoxTableCell.forTableColumn.
 */
class RowNamedCheckBoxCell<S> : CheckBoxTableCell<S, Boolean>() {
    override fun queryAccessibleAttribute(attribute: AccessibleAttribute, vararg parameters: Any?): Any? =
        if (attribute == AccessibleAttribute.TEXT && accessibleText.isNullOrBlank() && !isEmpty) {
            tableRow?.queryAccessibleAttribute(AccessibleAttribute.TEXT)
        } else {
            super.queryAccessibleAttribute(attribute, *parameters)
        }
}
