package ink.stroh.stfuok.adapter.ui.templates

import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty

/**
 * Legacy C# Support in the templates window (DEC X12, CS6): the box of the expert mode, kept apart so that it can be
 * removed later (DEC Q358).
 */
class LegacyCSharpChoice {
    /** "Legacy C# Support": the template's flag; a change of the scripts (CS6 P3). */
    val ticked: BooleanProperty = SimpleBooleanProperty(false)
}
