package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.components.DateTimeField
import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.Node
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * One block of the start-times dialog (old C5, ChooseSingleStartTimeControl): an fx:root component from
 * start-time-settings.fxml that shows a [StartTimesRow] and writes the choices back to it. Presentation only.
 */
class StartTimeSettings(bundle: ResourceBundle) : VBox() {
    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    @FXML lateinit var title: Label
    @FXML lateinit var ignore: CheckBox
    @FXML lateinit var uploadPrivate: CheckBox
    @FXML lateinit var useStartDate: CheckBox
    @FXML lateinit var startDate: DateTimeField
    @FXML lateinit var useStartSlot: CheckBox
    @FXML lateinit var startSlot: ComboBox<String>
    @FXML lateinit var explanation: Label

    init {
        FXMLLoader(StartTimeSettings::class.java.getResource("/ui/components/start-time-settings.fxml"), bundle).apply {
            setRoot(this@StartTimeSettings)
            setController(this@StartTimeSettings)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
    }

    fun show(row: StartTimesRow) {
        title.text = row.title
        listOf(ignore to row.ignore, uploadPrivate to row.uploadPrivate, useStartDate to row.useStartDate, useStartSlot to row.useStartSlot)
            .forEach { (box, value) -> box.selectedProperty().bindBidirectional(value) }
        startDate.valueProperty.bindBidirectional(row.startDate)
        startSlot.items.setAll(row.slotChoices)
        startSlot.selectionModel.select(row.startSlot.get())
        startSlot.selectionModel.selectedIndexProperty().addListener { _, _, index -> row.startSlot.set(index.toInt()) }
        uploadPrivate.disableProperty().bind(row.privateEnabled.not())
        useStartDate.disableProperty().bind(row.useStartDateEnabled.not())
        startDate.disableProperty().bind(row.startDateEnabled.not())
        useStartSlot.disableProperty().bind(row.startDateEnabled.not())
        startSlot.disableProperty().bind(row.startSlotEnabled.not())
        visible(row.showsSchedule, useStartDate, startDate)
        visible(row.showsSlot, useStartSlot, startSlot)
        visible(row.global, explanation)
    }

    private fun visible(shown: Boolean, vararg nodes: Node) = nodes.forEach {
        it.isVisible = shown
        it.isManaged = shown
    }
}
