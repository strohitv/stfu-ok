package ink.stroh.stfuok.adapter.ui.queue

import javafx.scene.control.ListCell
import java.util.ResourceBundle

/**
 * A cell of the queue list (spec/04): one [UploadItem] per cell, rebound to each item the ListView gives it and
 * unbound when the cell is empty, so no cell keeps a stale view model. [onShow] lets the list load the thumbnail.
 */
class UploadItemCell(
    bundle: ResourceBundle,
    private val onShow: (UploadItemViewModel) -> Unit,
    onAction: (UploadItemViewModel, ItemAction) -> Unit,
    onSkip: (UploadItemViewModel, Boolean) -> Unit,
) : ListCell<UploadItemViewModel>() {
    private val component = UploadItem(bundle).apply {
        this.onAction = onAction
        this.onSkip = onSkip
    }

    override fun updateItem(item: UploadItemViewModel?, empty: Boolean) {
        super.updateItem(item, empty)
        // AC3 P8: a screen reader reads the list's entry through its cell: the video's title and state.
        accessibleTextProperty().unbind()
        if (empty || item == null) {
            component.bind(null)
            graphic = null
            accessibleText = null
        } else {
            component.bind(item)
            graphic = component
            accessibleTextProperty().bind(component.accessibleTextProperty())
            onShow(item)
        }
    }
}
