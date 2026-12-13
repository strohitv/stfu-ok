package ink.stroh.stfuok.adapter.ui.queue

import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.CheckMenuItem
import javafx.scene.control.Label
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.ProgressBar
import javafx.scene.image.ImageView
import javafx.scene.layout.HBox
import java.util.ResourceBundle

/**
 * One entry of the upload queue (spec/04, analysis/02 C2): an fx:root component from upload-item.fxml, presentation
 * only. It shows the [UploadItemViewModel] it is bound to; the list's cells reuse it for other entries.
 */
class UploadItem(bundle: ResourceBundle) : HBox() {
    @FXML lateinit var thumbnail: ImageView
    @FXML lateinit var noThumbnail: Label
    @FXML lateinit var title: Label
    @FXML lateinit var progress: ProgressBar
    @FXML lateinit var status: Label
    @FXML lateinit var detail: Label
    @FXML lateinit var actions: MenuButton
    @FXML lateinit var startItem: MenuItem
    @FXML lateinit var pauseItem: MenuItem
    @FXML lateinit var continueItem: MenuItem
    @FXML lateinit var skipItem: CheckMenuItem
    @FXML lateinit var resetItem: MenuItem
    @FXML lateinit var cancelItem: MenuItem
    @FXML lateinit var removeItem: MenuItem

    init {
        FXMLLoader(UploadItem::class.java.getResource("/ui/components/upload-item.fxml"), bundle).apply {
            setRoot(this@UploadItem)
            setController(this@UploadItem)
        }.load<Any>()
    }

    /** Shows [model], or nothing for null (an empty cell); the old view model is let go of. */
    fun bind(model: UploadItemViewModel?) {
        unbind()
        if (model == null) return
        title.textProperty().bind(model.title)
        status.textProperty().bind(model.status)
        detail.textProperty().bind(model.detail)
        progress.progressProperty().bind(model.progress)
        thumbnail.imageProperty().bind(model.thumbnail)
        noThumbnail.visibleProperty().bind(model.thumbnail.isNull)
    }

    private fun unbind() {
        listOf(title, status, detail).forEach { it.textProperty().unbind(); it.text = "" }
        progress.progressProperty().unbind()
        progress.progress = 0.0
        thumbnail.imageProperty().unbind()
        thumbnail.image = null
        noThumbnail.visibleProperty().unbind()
        noThumbnail.isVisible = true
    }
}
