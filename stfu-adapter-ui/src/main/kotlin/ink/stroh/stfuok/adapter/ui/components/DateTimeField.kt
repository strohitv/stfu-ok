package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import java.util.ResourceBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.DatePicker
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory
import javafx.scene.layout.HBox
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * A local date and time (DEC Q184): a date picker plus hour and minute spinners, an fx:root component from
 * date-time-field.fxml. [valueProperty] follows every part.
 */
class DateTimeField(bundle: ResourceBundle) : HBox() {
    /** For FXML and Scene Builder: the app's bundle (its parts' spoken names, AC3). */
    constructor() : this(UiBundle.current)

    @FXML lateinit var date: DatePicker
    @FXML lateinit var hour: Spinner<Int>
    @FXML lateinit var minute: Spinner<Int>

    val valueProperty: ObjectProperty<LocalDateTime?> = SimpleObjectProperty(null)
    var value: LocalDateTime?
        get() = valueProperty.get()
        set(new) = valueProperty.set(new)

    private var syncing = false

    init {
        FXMLLoader(DateTimeField::class.java.getResource("/ui/components/date-time-field.fxml"), bundle).apply {
            setRoot(this@DateTimeField)
            setController(this@DateTimeField)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        hour.valueFactory = IntegerSpinnerValueFactory(0, 23, 0)
        minute.valueFactory = IntegerSpinnerValueFactory(0, 59, 0)
        valueProperty.addListener { _, _, new -> syncing { show(new) } }
        date.valueProperty().addListener { _ -> syncing { read() } }
        hour.valueProperty().addListener { _ -> syncing { read() } }
        minute.valueProperty().addListener { _ -> syncing { read() } }
    }

    private fun show(new: LocalDateTime?) {
        date.value = new?.toLocalDate()
        new?.let {
            hour.valueFactory.value = it.hour
            minute.valueFactory.value = it.minute
        }
    }

    private fun read() {
        value = date.value?.atTime(LocalTime.of(hour.value, minute.value))
    }

    private inline fun syncing(block: () -> Unit) {
        if (syncing) return
        syncing = true
        try {
            block()
        } finally {
            syncing = false
        }
    }
}
