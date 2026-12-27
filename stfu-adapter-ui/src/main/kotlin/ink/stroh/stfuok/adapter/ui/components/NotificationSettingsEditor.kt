package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.TextField
import javafx.scene.layout.GridPane
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * "Benachrichtigungen verwalten" (old W6 tab "Benachrichtigungen", C3 later; DEC Q194-Q196): an fx:root component from
 * notification-settings-editor.fxml showing a [NotificationSettingsModel], one row per event. Presentation only.
 */
class NotificationSettingsEditor(private val bundle: ResourceBundle) : VBox() {
    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    /** One event: its label and the desktop and mail checkboxes. */
    class Row(val event: Label, val desktop: CheckBox, val mail: CheckBox)

    @FXML lateinit var title: Label
    @FXML lateinit var grid: GridPane
    @FXML lateinit var receiver: TextField
    @FXML lateinit var mailHint: Label

    var rows: List<Row> = emptyList()
        private set

    init {
        FXMLLoader(NotificationSettingsEditor::class.java.getResource("/ui/components/notification-settings-editor.fxml"), bundle).apply {
            setRoot(this@NotificationSettingsEditor)
            setController(this@NotificationSettingsEditor)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
    }

    fun bind(model: NotificationSettingsModel) {
        rows = model.events.indices.map { index ->
            Row(Label(model.events[index]), CheckBox(bundle.getString("notificationSettings.desktop")), CheckBox(bundle.getString("notificationSettings.mail"))).also { row ->
                row.desktop.selectedProperty().bindBidirectional(model.desktop[index])
                row.mail.selectedProperty().bindBidirectional(model.mail[index])
                row.mail.disableProperty().bind(model.mailEnabled.not())
                grid.addRow(index, row.event, row.desktop, row.mail)
            }
        }
        receiver.textProperty().bindBidirectional(model.receiver)
        receiver.disableProperty().bind(model.mailEnabled.not())
        mailHint.text = model.mailHint
        mailHint.visibleProperty().bind(model.mailEnabled.not())
        mailHint.managedProperty().bind(model.mailEnabled.not())
    }
}
