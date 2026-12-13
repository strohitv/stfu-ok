package ink.stroh.stfuok.adapter.ui.queue

import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * What one upload item shows (spec/04): plain JavaFX properties, no domain types, so the UploadItem component knows
 * nothing about the core. Filled only on the JavaFX Application Thread by [UploadItemPresenter].
 */
class UploadItemViewModel(val entryId: Long) {
    val title: StringProperty = SimpleStringProperty("")

    /** The first status line: state or running step. */
    val status: StringProperty = SimpleStringProperty("")

    /** The CSS class of the state, for its background color (DEC M4). */
    val styleClass: StringProperty = SimpleStringProperty("")

    // What the presenter remembers between events; read and written on the JavaFX thread only.
    internal var running = false
    internal var step: String? = null
    internal var confirmedBytes = 0L
    internal var fileSize = 0L
}
