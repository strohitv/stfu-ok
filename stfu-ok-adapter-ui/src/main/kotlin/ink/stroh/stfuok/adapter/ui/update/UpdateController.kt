package ink.stroh.stfuok.adapter.ui.update

import javafx.beans.binding.BooleanExpression
import javafx.fxml.FXML
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.ProgressBar
import javafx.scene.control.ProgressIndicator
import javafx.scene.layout.StackPane

/** The view update.fxml (old W13, DEC W3): the [UpdateModel]'s offer and download state. */
class UpdateController {
    @FXML lateinit var versionText: Label
    @FXML lateinit var notesBox: StackPane
    @FXML lateinit var status: Label
    @FXML lateinit var progress: ProgressBar
    @FXML lateinit var retryButton: Button
    @FXML lateinit var cancelPendingButton: Button
    @FXML lateinit var installButton: Button
    @FXML lateinit var downloadPageButton: Button
    @FXML lateinit var browserButton: Button
    @FXML lateinit var laterButton: Button

    /** Shows [model] with its notes in [notes]; "Später" calls [later]. */
    fun show(model: UpdateModel, notes: NotesView, later: () -> Unit) {
        versionText.textProperty().bind(model.versionText)
        notesBox.children.setAll(notes)
        notes.show(model.notes.get())
        status.textProperty().bind(model.status)
        progress.progress = ProgressIndicator.INDETERMINATE_PROGRESS
        val idle = model.downloading.not().and(model.pending.not()).and(model.failed.not())
        visible(progress, model.downloading)
        visible(installButton, model.installable.and(idle))
        visible(downloadPageButton, model.installable.not())
        visible(retryButton, model.failed)
        visible(cancelPendingButton, model.pending)
        visible(browserButton, model.notesPage.isNotNull)
        installButton.setOnAction { model.install() }
        retryButton.setOnAction { model.install() }
        downloadPageButton.setOnAction { model.openDownloadPage() }
        cancelPendingButton.setOnAction { model.cancelPending() }
        browserButton.setOnAction { model.openNotesPage() }
        laterButton.setOnAction { later() }
    }

    private fun visible(node: Node, shown: BooleanExpression) {
        node.visibleProperty().bind(shown)
        node.managedProperty().bind(shown)
    }
}
