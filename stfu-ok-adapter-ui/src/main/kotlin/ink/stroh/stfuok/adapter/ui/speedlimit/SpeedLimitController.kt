package ink.stroh.stfuok.adapter.ui.speedlimit

import javafx.beans.property.ObjectProperty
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

    /** Bidirectional bindings hold their ends weakly; the object view of the number property is kept here. */
    private val numberView: ObjectProperty<Int> = model.number.asObject()

    @FXML
    fun initialize() {
        enabled.selectedProperty().bindBidirectional(model.enabled)
        number.valueFactory = IntegerSpinnerValueFactory(ShownLimit.MIN_NUMBER, ShownLimit.MAX_NUMBER, model.number.get())
        number.valueFactory.valueProperty().bindBidirectional(numberView)
        number.valueFactory.converter = keepingOnOtherText(number.valueFactory.converter)
        unit.items.setAll(SpeedUnit.entries)
        unit.converter = object : StringConverter<SpeedUnit>() {
            override fun toString(unit: SpeedUnit?) = unit?.let { resources.getString("queue.speedLimit.unit.${it.name}") } ?: ""
            override fun fromString(text: String?) = null
        }
        unit.valueProperty().bindBidirectional(model.unit)
        model.onError = showError ?: ::warn
        model.start()
    }

    /**
     * Text that is no number keeps the current value and puts it back into the field (DEC S3); the spinner commits
     * through this converter on Enter and when it loses the focus.
     */
    private fun keepingOnOtherText(numbers: StringConverter<Int>) = object : StringConverter<Int>() {
        override fun toString(value: Int?): String = numbers.toString(value)
        override fun fromString(text: String?): Int = text?.trim()?.toIntOrNull() ?: number.value.also { number.cancelEdit() }
    }

    private fun warn(text: String) {
        Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
            title = resources.getString("queue.error.title")
            headerText = null
        }.show()
    }
}
