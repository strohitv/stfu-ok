package ink.stroh.stfuok.adapter.ui.queue

import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * What one upload item shows (spec/04): plain JavaFX properties, no domain types, so the UploadItem component knows
 * nothing about the core. Filled only on the JavaFX Application Thread by [UploadItemPresenter].
 */
class UploadItemViewModel(val entryId: Long) {
    val title: StringProperty = SimpleStringProperty("")
}
