package ink.stroh.stfuok.adapter.ui.starttimes

import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/** The view start-times.fxml (old W9): the global block and one [StartTimeSettings] per path of the [StartTimesModel]. */
class StartTimesController {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var globalBox: VBox
    @FXML lateinit var paths: VBox
    @FXML lateinit var startButton: Button
    @FXML lateinit var cancelButton: Button

    /** The global block, made with this view's bundle. */
    lateinit var global: StartTimeSettings
        private set

    @FXML fun initialize() {
        global = StartTimeSettings(resources)
        globalBox.children.setAll(global)
    }

    /** Shows what the model read; "Start" and "Abbrechen" call [start] and [cancel]. */
    fun show(model: StartTimesModel, start: () -> Unit, cancel: () -> Unit) {
        global.show(model.global)
        paths.children.setAll(model.rows.map { row -> StartTimeSettings(resources).also { it.show(row) } })
        startButton.setOnAction { start() }
        cancelButton.setOnAction { cancel() }
    }
}
