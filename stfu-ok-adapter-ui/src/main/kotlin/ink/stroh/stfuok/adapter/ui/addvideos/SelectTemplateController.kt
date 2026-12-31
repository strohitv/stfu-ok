package ink.stroh.stfuok.adapter.ui.addvideos

import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label

/** The view select-template.fxml (old W4). */
class SelectTemplateController {
    @FXML lateinit var explanation: Label
    @FXML lateinit var templates: ComboBox<String>
    @FXML lateinit var applyButton: Button
    @FXML lateinit var cancelButton: Button

    /** "Einspielen" hands the chosen index to [apply] (only with a choice), "Abbrechen" calls [cancel]. */
    fun show(names: List<String>, apply: (Int) -> Unit, cancel: () -> Unit) {
        templates.items.setAll(names)
        applyButton.disableProperty().bind(templates.selectionModel.selectedIndexProperty().lessThan(0))
        applyButton.setOnAction { apply(templates.selectionModel.selectedIndex) }
        cancelButton.setOnAction { cancel() }
    }
}
