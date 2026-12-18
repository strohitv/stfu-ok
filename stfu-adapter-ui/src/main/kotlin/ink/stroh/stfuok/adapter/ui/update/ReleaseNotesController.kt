package ink.stroh.stfuok.adapter.ui.update

import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.layout.StackPane

/** The view release-notes.fxml (old W12): the notes of a [ReleaseNotesModel] and its checkbox. */
class ReleaseNotesController {
    @FXML lateinit var heading: Label
    @FXML lateinit var notesBox: StackPane
    @FXML lateinit var showAtStart: CheckBox
    @FXML lateinit var closeButton: Button

    /** Shows the notes in [notes]; "Schließen" calls [close]. */
    fun show(model: ReleaseNotesModel, notes: NotesView, close: () -> Unit) {
        notesBox.children.setAll(notes)
        notes.show(model.notes.get())
        showAtStart.selectedProperty().bindBidirectional(model.showAtStart)
        closeButton.setOnAction { close() }
    }
}
