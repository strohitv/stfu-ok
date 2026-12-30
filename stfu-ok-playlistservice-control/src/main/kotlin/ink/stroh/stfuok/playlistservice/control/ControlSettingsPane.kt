package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.keys.AccessibleViews
import javafx.fxml.FXML
import ink.stroh.stfuok.keys.WindowKeys
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.PasswordField
import javafx.scene.control.RadioButton
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import javafx.util.StringConverter

/** The settings dialog's view (DEC Q314 c, Q316, Q317, Q320) over [model]; [onClose] closes its window. */
class ControlSettingsPane(private val texts: ControlTexts, private val model: ControlSettingsModel) : VBox() {
    /** BUG5b: the groups as sections and pages. */
    @FXML lateinit var settingsPages: ink.stroh.stfuok.keys.SettingsPages
    @FXML lateinit var local: RadioButton
    @FXML lateinit var other: RadioButton
    @FXML lateinit var serviceFolder: TextField
    @FXML lateinit var serviceJar: TextField
    @FXML lateinit var address: TextField
    @FXML lateinit var accessKey: PasswordField
    @FXML lateinit var certificate: Label
    @FXML lateinit var forget: Button
    @FXML lateinit var test: Button
    @FXML lateinit var testResult: Label
    @FXML lateinit var language: ComboBox<String>
    @FXML lateinit var appearance: ComboBox<ink.stroh.stfuok.keys.Palettes.Choice>
    @FXML lateinit var noTray: javafx.scene.control.CheckBox
    @FXML lateinit var notices: javafx.scene.control.CheckBox
    @FXML lateinit var startWithLogin: javafx.scene.control.CheckBox
    @FXML lateinit var startWithWindow: javafx.scene.control.CheckBox

    var onClose: () -> Unit = {}

    init {
        FXMLLoader(ControlSettingsPane::class.java.getResource("/ui/playlistservice/playlistservice-control-settings.fxml"), texts.bundle).apply {
            setRoot(this@ControlSettingsPane)
            setController(this@ControlSettingsPane)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        // KB3 test 40: the keys written in the view, in the settings window.
        sceneProperty().addListener { _, _, scene -> scene?.let { WindowKeys.install(it, texts.locale) } }
        model.load()
        other.selectedProperty().bindBidirectional(model.other)
        local.isSelected = !model.other.get()
        serviceFolder.textProperty().bindBidirectional(model.serviceFolder)
        serviceFolder.promptText = texts.text("settings.default")
        serviceJar.textProperty().bindBidirectional(model.serviceJar)
        serviceJar.promptText = texts.text("settings.default")
        address.textProperty().bindBidirectional(model.otherService.address)
        accessKey.textProperty().bindBidirectional(model.otherService.accessKey)
        certificate.textProperty().bind(model.otherService.certificate)
        testResult.textProperty().bind(model.otherService.testResult)
        val othersOnly = other.selectedProperty().not()
        startWithWindow.selectedProperty().bindBidirectional(model.startWithWindow)
        listOf(serviceFolder, serviceJar, startWithWindow).forEach { it.disableProperty().bind(other.selectedProperty()) }
        listOf(address, accessKey, test).forEach { it.disableProperty().bind(othersOnly) }
        forget.disableProperty().bind(othersOnly.or(model.otherService.fingerprint.isNull))
        language.items.setAll("", "de", "en")
        language.converter = object : StringConverter<String>() {
            override fun toString(tag: String?) = texts.text(if (tag.isNullOrEmpty()) "settings.language.system" else "settings.language.$tag")
            override fun fromString(text: String?) = language.items.firstOrNull { toString(it) == text }
        }
        language.valueProperty().bindBidirectional(model.language)
        appearance.items.setAll(ink.stroh.stfuok.keys.Palettes.Choice.entries)
        appearance.converter = object : StringConverter<ink.stroh.stfuok.keys.Palettes.Choice>() {
            override fun toString(choice: ink.stroh.stfuok.keys.Palettes.Choice?) = choice?.let { texts.text("settings.appearance.${it.name}") }.orEmpty()
            override fun fromString(text: String?): ink.stroh.stfuok.keys.Palettes.Choice? = null
        }
        appearance.valueProperty().bindBidirectional(model.appearance)
        noTray.selectedProperty().bindBidirectional(model.noTray)
        notices.selectedProperty().bindBidirectional(model.notices)
        startWithLogin.selectedProperty().bindBidirectional(model.startWithLogin)
        startWithLogin.disableProperty().bind(model.startWithLoginAvailable.not())
        val saved = model.onSaved
        model.onSaved = { settings ->
            saved(settings)
            onClose()
        }
    }

    @FXML fun forget() = model.otherService.forget()

    @FXML fun test() = model.otherService.testConnection()

    @FXML fun save() {
        model.save()
    }

    @FXML fun cancel() = onClose()
}
