package ink.stroh.stfuok.adapter.ui.queue

import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableSet
import javafx.scene.image.Image
import java.time.Instant

/**
 * What one upload item shows (spec/04): plain JavaFX properties, no domain types, so the UploadItem component knows
 * nothing about the core. Filled only on the JavaFX Application Thread by [UploadItemPresenter].
 */
class UploadItemViewModel(val entryId: Long) {
    val title: StringProperty = SimpleStringProperty("")

    /** The scaled thumbnail; null shows the placeholder "Kein Thumbnail" (DEC Q139). */
    val thumbnail: ObjectProperty<Image?> = SimpleObjectProperty(null)

    /** The first status line: state or running step. */
    val status: StringProperty = SimpleStringProperty("")

    /** The second status line: time used and left, or a notice. */
    val detail: StringProperty = SimpleStringProperty("")

    /** 0..1, or -1 while it runs without a known share (ProgressBar's indeterminate value). */
    val progress: DoubleProperty = SimpleDoubleProperty(0.0)

    /** The menu entries offered now. */
    val actions: ObservableSet<ItemAction> = FXCollections.observableSet()

    /** The "Überspringen" check item: checked, and whether it can be used. */
    val skipped: BooleanProperty = SimpleBooleanProperty(false)
    val skipEnabled: BooleanProperty = SimpleBooleanProperty(false)

    /** The CSS class of the state, for its background color (DEC M4). */
    val styleClass: StringProperty = SimpleStringProperty("")

    /** The version of the entry shown, for commands and to ignore older reads (spec/09 rule 4). */
    var version = 0L
        internal set

    /** The entry's place in the queue order; the list sorts by it (DEC N4). */
    var position = 0L
        internal set

    // What the presenter remembers between events; read and written on the JavaFX thread only.
    internal var running = false
    internal var successful = false
    internal var step: String? = null
    internal var confirmedBytes = 0L
    internal var fileSize = 0L
    internal var stepStartedAt: Instant? = null
    internal var thumbnailPath: String? = null
    internal var thumbnailRequested = false
    internal var firstProgress: Pair<Instant, Long>? = null
}
