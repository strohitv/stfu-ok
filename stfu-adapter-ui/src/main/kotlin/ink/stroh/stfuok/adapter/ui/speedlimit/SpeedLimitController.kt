package ink.stroh.stfuok.adapter.ui.speedlimit

import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory
import javafx.util.StringConverter
import java.util.ResourceBundle

/**
 * Controller of the speed limit row under the queue (DEC Q152, S1-S3), a Spring prototype: binds checkbox, number and
 * unit to its [model] and starts it. A refused change is shown through [showError], by default a warning dialog.
 */
class SpeedLimitController(
    private val model: SpeedLimitModel,
    private val showError: ((String) -> Unit)? = null,
) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var enabled: CheckBox
    @FXML lateinit var number: Spinner<Int>
    @FXML lateinit var unit: ComboBox<SpeedUnit>

    @FXML
    fun initialize() {
        enabled.selectedProperty().bindBidirectional(model.enabled)
        number.valueFactory = IntegerSpinnerValueFactory(ShownLimit.MIN_NUMBER, ShownLimit.MAX_NUMBER, model.number.get())
        model.number.addListener { _, _, value -> number.valueFactory.value = value.toInt() }
        unit.items.setAll(SpeedUnit.entries)
        unit.converter = object : StringConverter<SpeedUnit>() {
            override fun toString(unit: SpeedUnit?) = unit?.let { resources.getString("queue.speedLimit.unit.${it.name}") } ?: ""
            override fun fromString(text: String?) = null
        }
        unit.valueProperty().bindBidirectional(model.unit)
        model.onError = showError ?: ::warn
        model.start()
    }

    private fun warn(text: String) {
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = resources.getString("queue.error.title")
            headerText = null
        }.show()
    }
}
