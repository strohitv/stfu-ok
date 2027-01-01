package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.control.TableCell
import javafx.scene.control.TableRow

/**
 * DEC Q396 a: JavaFX gives a table row no name of its own, and the row gets the focus when its table has it; so the row
 * is read by the texts of its visible cells, in the order of the columns. A row with an accessibleText keeps that.
 */
internal class CellsNamedRow<S> : TableRow<S>() {
    override fun queryAccessibleAttribute(attribute: AccessibleAttribute, vararg parameters: Any?): Any? {
        if (attribute != AccessibleAttribute.TEXT || !accessibleText.isNullOrBlank() || isEmpty || item == null) {
            return super.queryAccessibleAttribute(attribute, *parameters)
        }
        return childrenUnmodifiable.filterIsInstance<TableCell<*, *>>().filter { it.isVisible }
            .mapNotNull { cell -> cell.text?.takeIf { it.isNotBlank() } }
            .joinToString(", ").ifEmpty { null }
    }
}
