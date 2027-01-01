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
    @FXML lateinit var browserButton: Button
    @FXML lateinit var closeButton: Button

    /** Shows the notes in [notes]; "Im Browser öffnen" gives their page to [browser] (DEC Q397); "Schließen" calls [close]. */
    fun show(model: ReleaseNotesModel, notes: NotesView, close: () -> Unit, browser: (String) -> Unit) {
        notesBox.children.setAll(notes)
        // DEC Q396 a: a screen reader names the notes by the heading; Windows names a text area by its label (Q406 a).
        heading.labelFor = notes.area
        notes.show(model.notes.get())
        showAtStart.selectedProperty().bindBidirectional(model.showAtStart)
        browserButton.visibleProperty().bind(model.page.isNotNull)
        browserButton.managedProperty().bind(browserButton.visibleProperty())
        browserButton.setOnAction { model.page.get()?.let(browser) }
        closeButton.setOnAction { close() }
    }
}
