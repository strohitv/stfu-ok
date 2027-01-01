package ink.stroh.stfuok.adapter.ui.fx

import javafx.fxml.FXML
import javafx.scene.control.Label

/** Test controller with a constructor argument, so only a controller factory can create it. */
class SampleController(val createdBy: String) {
    @FXML
    lateinit var greeting: Label
}
