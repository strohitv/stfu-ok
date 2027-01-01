package ink.stroh.stfuok.adapter.ui.settings

import javafx.scene.control.ComboBox
import javafx.util.StringConverter
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import java.util.ResourceBundle
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.PasswordField
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory
import javafx.scene.control.TextField

/**
 * Controller of the settings dialog (DEC Q151, P6, P7), a Spring prototype without dependencies: the dialog that
 * opens it hands it the [SettingsModel] through [bind]. The spinners start at the domain minimums.
 */
class SettingsController(
    private val folders: LegacyCSharpFolders = FxLegacyCSharpFolders(),
    private val scripts: ScriptFiles = FxScriptFiles(),
) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var settingsPages: ink.stroh.stfuok.keys.SettingsPages
    @FXML lateinit var legacyCSharpGroup: ink.stroh.stfuok.keys.SettingsPage
    @FXML lateinit var legacyCSharpFolder: TextField
    @FXML lateinit var legacyCSharpResult: Label
    @FXML lateinit var pollingSeconds: Spinner<Int>
    @FXML lateinit var safetyRescanOn: CheckBox
    @FXML lateinit var safetyRescanMinutes: Spinner<Int>
    @FXML lateinit var stabilitySeconds: Spinner<Int>
    @FXML lateinit var ignoredFiles: TextField
    @FXML lateinit var madeForKidsDefault: CheckBox
    @FXML lateinit var commandLine: TextField
    @FXML lateinit var closeAppWhenCommandStarts: CheckBox
    @FXML lateinit var scriptPath: TextField
    @FXML lateinit var closeAppWhenScriptStarts: CheckBox
    @FXML lateinit var chooseScriptButton: Button
    @FXML lateinit var showReleaseNotes: CheckBox
    @FXML lateinit var includePreReleases: CheckBox
    @FXML lateinit var language: ComboBox<String>
    @FXML lateinit var noVisibleTray: javafx.scene.control.CheckBox
    @FXML lateinit var appearance: ComboBox<ink.stroh.stfuok.core.domain.Appearance>
    @FXML lateinit var playlistServiceOn: CheckBox
    @FXML lateinit var playlistServiceAddress: TextField
    @FXML lateinit var playlistServiceKey: PasswordField
    @FXML lateinit var playlistServiceCertificate: Label
    @FXML lateinit var forgetCertificateButton: Button
    @FXML lateinit var testConnectionButton: Button
    @FXML lateinit var playlistServiceTestResult: Label

    private var model: SettingsModel? = null

    /** Bidirectional bindings hold their ends weakly; the object views of the number properties are kept here. */
    private val objectViews = mutableListOf<ObjectProperty<Int>>()

    fun bind(model: SettingsModel) {
        this.model = model
        // BUG5b P8: a refused field's page is shown and the field focused, before the message.
        model.onRefusedField = { field -> fieldNamed(field)?.let(settingsPages::showPageOf) }
        spinner(pollingSeconds, SettingsModel.MIN_POLLING_SECONDS, model.pollingSeconds)
        spinner(safetyRescanMinutes, SettingsModel.MIN_SAFETY_RESCAN_MINUTES, model.safetyRescanMinutes)
        spinner(stabilitySeconds, SettingsModel.MIN_STABILITY_SECONDS, model.stabilitySeconds)
        safetyRescanOn.selectedProperty().bindBidirectional(model.safetyRescanOn)
        safetyRescanMinutes.disableProperty().bind(safetyRescanOn.selectedProperty().not())
        ignoredFiles.textProperty().bindBidirectional(model.ignoredFiles)
        madeForKidsDefault.selectedProperty().bindBidirectional(model.madeForKidsDefault)
        commandLine.textProperty().bindBidirectional(model.commandLine)
        closeAppWhenCommandStarts.selectedProperty().bindBidirectional(model.closeAppWhenCommandStarts)
        scriptPath.textProperty().bindBidirectional(model.scriptPath)
        closeAppWhenScriptStarts.selectedProperty().bindBidirectional(model.closeAppWhenScriptStarts)
        showReleaseNotes.selectedProperty().bindBidirectional(model.showReleaseNotes)
        includePreReleases.selectedProperty().bindBidirectional(model.includePreReleases)
        language.items.setAll(UiLanguage.SUPPORTED)
        language.converter = object : StringConverter<String>() {
            override fun toString(tag: String?): String = tag?.let { resources.getString("settings.language.$it") }.orEmpty()
            override fun fromString(text: String?): String? = UiLanguage.SUPPORTED.firstOrNull { toString(it) == text }
        }
        language.valueProperty().bindBidirectional(model.language)
        noVisibleTray.selectedProperty().bindBidirectional(model.noVisibleTray)
        appearance.items.setAll(ink.stroh.stfuok.core.domain.Appearance.entries)
        appearance.converter = object : StringConverter<ink.stroh.stfuok.core.domain.Appearance>() {
            override fun toString(choice: ink.stroh.stfuok.core.domain.Appearance?): String = choice?.let { resources.getString("settings.appearance.${it.name}") }.orEmpty()

            override fun fromString(text: String?): ink.stroh.stfuok.core.domain.Appearance? = null
        }
        appearance.valueProperty().bindBidirectional(model.appearance)
        bindPlaylistService(model.playlistService)
        bindLegacyCSharp(model.legacyCSharp)
    }

    /** CS6 P9: the group only on Windows (DEC Q362); a missing requirement in the warning style (P6). */
    private fun bindLegacyCSharp(group: LegacyCSharpGroup) {
        legacyCSharp = group
        // BUG4 P1: a typed folder is checked when the field is left, not on every character.
        legacyCSharpFolder.focusedProperty().addListener { _, _, focused -> if (!focused) group.enter(legacyCSharpFolder.text) }
        legacyCSharpGroup.visibleProperty().bind(group.available)
        legacyCSharpGroup.managedProperty().bind(group.available)
        legacyCSharpFolder.textProperty().bindBidirectional(group.folder)
        legacyCSharpResult.textProperty().bind(group.result)
        group.result.addListener { _, _, text ->
            val warning = text.startsWith(ink.stroh.stfuok.adapter.ui.templates.LegacyCSharpTexts.SIGN)
            if (warning) legacyCSharpResult.styleClass.add(WARNING) else legacyCSharpResult.styleClass.remove(WARNING)
        }
    }

    private var legacyCSharp: LegacyCSharpGroup? = null

    /** The control of a field that a refusal names (the core's names, SettingsService, PlaylistServiceConnectionService). */
    private fun fieldNamed(field: String): javafx.scene.Node? = when (field) {
        "pollingInterval" -> pollingSeconds
        "safetyRescanInterval" -> safetyRescanMinutes
        "stabilityPeriod" -> stabilitySeconds
        "playlistServiceAddress" -> playlistServiceAddress
        "playlistServiceAccessKey" -> playlistServiceKey
        SettingsModel.LEGACY_FOLDER -> legacyCSharpFolder
        else -> null
    }

    /** "Durchsuchen..." (CS6 P9): chooses the folder of the old installation, starting at the current one; BUG4: checks it. */
    @FXML fun chooseLegacyCSharpFolder() {
        folders.choose(legacyCSharpFolder.scene?.window, resources.getString("settings.legacyCSharp.choose"), legacyCSharpFolder.text)
            ?.let { chosen -> legacyCSharp?.enter(chosen) ?: run { legacyCSharpFolder.text = chosen } }
    }

    /** PS7b P5, P6: the fields work only while the service is used; "Vergessen" only with a remembered certificate. */
    private fun bindPlaylistService(group: PlaylistServiceGroup) {
        playlistServiceOn.selectedProperty().bindBidirectional(group.enabled)
        playlistServiceAddress.textProperty().bindBidirectional(group.address)
        playlistServiceKey.textProperty().bindBidirectional(group.accessKey)
        playlistServiceKey.promptTextProperty().bind(group.accessKeyPrompt)
        playlistServiceCertificate.textProperty().bind(group.certificate)
        playlistServiceTestResult.textProperty().bind(group.testResult)
        val off = playlistServiceOn.selectedProperty().not()
        listOf(playlistServiceAddress, playlistServiceKey, testConnectionButton).forEach { it.disableProperty().bind(off) }
        forgetCertificateButton.disableProperty().bind(off.or(group.fingerprint.isNull))
    }

    private fun spinner(spinner: Spinner<Int>, minimum: Int, value: IntegerProperty) {
        spinner.valueFactory = IntegerSpinnerValueFactory(minimum, Int.MAX_VALUE, value.get())
        val objectView = value.asObject()
        objectViews += objectView
        spinner.valueFactory.valueProperty().bindBidirectional(objectView)
    }

    /** "Speichern": takes numbers typed but not yet confirmed, then saves. */
    @FXML fun save() {
        listOf(pollingSeconds, safetyRescanMinutes, stabilitySeconds).forEach(::commit)
        model?.save()
    }

    /** Text that is no number goes back to the spinner's value. */
    private fun commit(spinner: Spinner<Int>) {
        try {
            spinner.commitValue()
        } catch (_: NumberFormatException) {
            spinner.cancelEdit()
        }
    }

    /** "...": chooses the script, starting at the current one; cancelling keeps it (DEC V2). */
    @FXML fun chooseScript() {
        scripts.choose(scriptPath.scene?.window, resources.getString("settings.chooseScript.title"), scriptPath.text)?.let { scriptPath.text = it }
    }

    /** "Vergessen" (DEC Q289): forgets the remembered certificate in the dialog. */
    @FXML fun forgetCertificate() {
        model?.playlistService?.forget()
    }

    /** "Verbindung testen" (PS7b P5). */
    @FXML fun testConnection() {
        model?.playlistService?.testConnection()
    }

    /** "Abbrechen": closes without saving. */
    @FXML fun cancel() {
        ignoredFiles.scene?.window?.hide()
    }

    private companion object {
        /** The style class of the warning of Legacy C# Support (stfu-ok.css). */
        const val WARNING = "legacy-warning"
    }
}
