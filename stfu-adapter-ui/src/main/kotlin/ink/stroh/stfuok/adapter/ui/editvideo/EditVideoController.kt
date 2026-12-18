package ink.stroh.stfuok.adapter.ui.editvideo

import ink.stroh.stfuok.adapter.ui.components.VideoDetailsEditor
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.layout.StackPane
import java.util.ResourceBundle

/** The view edit-video.fxml (old W5): the details editor of an [EditVideoModel]. */
class EditVideoController {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var editorBox: StackPane
    @FXML lateinit var applyButton: Button
    @FXML lateinit var cancelButton: Button

    /** The details editor, made with this view's bundle. */
    lateinit var editor: VideoDetailsEditor
        private set

    @FXML fun initialize() {
        editor = VideoDetailsEditor(resources)
        editorBox.children.setAll(editor)
    }

    /** "Übernehmen" applies the edits, "Abbrechen" calls [cancel]. */
    fun show(model: EditVideoModel, cancel: () -> Unit) {
        editor.bind(model.editor)
        applyButton.setOnAction { model.apply() }
        cancelButton.setOnAction { cancel() }
    }
}
