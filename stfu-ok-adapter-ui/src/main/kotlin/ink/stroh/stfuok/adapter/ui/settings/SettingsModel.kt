package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import java.time.Duration
import java.util.concurrent.Executor

/** One settings dialog (DEC Q151, P6, P7): the fields in whole seconds and minutes; port calls on the core executor. */
class SettingsModel(
    private val settings: SettingsPort,
    private val updates: UpdatePort,
    private val connection: PlaylistServiceConnectionPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
    /** CS6: Legacy C# Support's folder and check; none where it is not wired. */
    legacyCSharpSupport: ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort? = null,
    /** CS6 P9, DEC Q362: the group only on Windows. */
    windows: Boolean = false,
) {
    val pollingSeconds: IntegerProperty = SimpleIntegerProperty()
    val safetyRescanOn: BooleanProperty = SimpleBooleanProperty()
    val safetyRescanMinutes: IntegerProperty = SimpleIntegerProperty(DEFAULT_RESCAN_MINUTES)
    val stabilitySeconds: IntegerProperty = SimpleIntegerProperty()
    val ignoredFiles: StringProperty = SimpleStringProperty("")
    val madeForKidsDefault: BooleanProperty = SimpleBooleanProperty()

    /** Group "Updates" (DEC W3): the Updater options, saved with "Speichern". */
    val showReleaseNotes: BooleanProperty = SimpleBooleanProperty()
    val includePreReleases: BooleanProperty = SimpleBooleanProperty()

    /** Group "Aktion am Ende" (DEC V1, V2). */
    val commandLine: StringProperty = SimpleStringProperty("")
    val closeAppWhenCommandStarts: BooleanProperty = SimpleBooleanProperty()
    val scriptPath: StringProperty = SimpleStringProperty("")
    val closeAppWhenScriptStarts: BooleanProperty = SimpleBooleanProperty()

    /** Group "Sprache" (DEC Q242): the language tag ("de", "en"); "Speichern" switches the app at once (DEC X5). */
    val language: StringProperty = SimpleStringProperty(messages.locale.language)
    private var storedLanguage: String? = null

    /** KB4 P7 (DEC Q271 a): "Kein Tray-Symbol sichtbar"; after a save [onTrayChanged] gets it (the icon goes or comes). */
    val noVisibleTray: BooleanProperty = SimpleBooleanProperty(false)
    var onTrayChanged: (Boolean) -> Unit = {}

    /** AC4b P1 (DEC X11): "Darstellung"; after a save [onAppearanceChanged] gets it (every window switches at once). */
    val appearance: javafx.beans.property.ObjectProperty<ink.stroh.stfuok.core.domain.Appearance> =
        javafx.beans.property.SimpleObjectProperty(ink.stroh.stfuok.core.domain.Appearance.SYSTEM)
    var onAppearanceChanged: (ink.stroh.stfuok.core.domain.Appearance) -> Unit = {}

    /** Group "Playlistservice" (DEC Q289, PS7b P5, P6). */
    val playlistService = PlaylistServiceGroup(connection, messages, core, fx, caller) { onError(it) }

    /** Group "Legacy C# Support" (CS6 P9). */
    val legacyCSharp = LegacyCSharpGroup(legacyCSharpSupport, windows, messages, core, fx, caller)

    /** Called on the JavaFX thread once the fields are filled: the dialog shows. */
    var onOpen: () -> Unit = {}

    /** Gets the German text of a refusal, on the JavaFX thread; the app shows a warning dialog (DEC P7). */
    var onError: (String) -> Unit = {}

    /** Called on the JavaFX thread after a successful save: an open playlist service window connects again (PS7b P7). */
    var onConnectionChanged: () -> Unit = {}

    /** Called on the JavaFX thread when the dialog must close. */
    var onClose: () -> Unit = {}

    /** BUG5b P8: told before [onError] when a refusal names a field ("pollingInterval", "legacyCSharpFolder", ...). */
    var onRefusedField: (String) -> Unit = {}

    /** Reads the stored settings, then fills the fields and opens. */
    fun open() = core.execute {
        val options = (updates.options(caller) as? UseCaseResult.Success)?.value
        val stored = (connection.connection(caller) as? UseCaseResult.Success)?.value
        when (val read = settings.settings(caller)) {
            is UseCaseResult.Success -> fx.execute {
                fill(read.value)
                stored?.let(playlistService::fill)
                options?.let {
                    showReleaseNotes.set(it.showReleaseNotes)
                    includePreReleases.set(it.includePreReleases)
                }
                onOpen()
                legacyCSharp.read()
            }
            is UseCaseResult.Failure -> fx.execute { onError(text(read.error)) }
        }
    }

    /** "Speichern", on the JavaFX thread: saves the fields, then the playlist service connection, and closes on success. */
    fun save() {
        val edit = EditSettings(
            pollingInterval = Duration.ofSeconds(pollingSeconds.get().toLong()),
            safetyRescanInterval = if (safetyRescanOn.get()) Duration.ofMinutes(safetyRescanMinutes.get().toLong()) else null,
            stabilityPeriod = Duration.ofSeconds(stabilitySeconds.get().toLong()),
            ignoredFiles = ignoredFiles.get(),
            madeForKidsDefault = madeForKidsDefault.get(),
            endActions = EndActionSettings(commandLine.get(), closeAppWhenCommandStarts.get(), scriptPath.get(), closeAppWhenScriptStarts.get()),
            language = language.get().takeUnless { storedLanguage == null && it == messages.locale.language },
            noVisibleTray = noVisibleTray.get(),
            appearance = appearance.get(),
        )
        val chosen = language.get()
        val options = UpdaterOptions(showReleaseNotes.get(), includePreReleases.get())
        val service = playlistService.edit()
        val legacyFolder = legacyCSharp.folder.get()
        core.execute {
            when (val saved = settings.saveSettings(caller, edit)) {
                is UseCaseResult.Success -> {
                    updates.changeOptions(caller, options)
                    (connection.saveConnection(caller, service) as? UseCaseResult.Failure)?.let { refused ->
                        return@execute fx.execute { refusedField(refused.error); onError(playlistService.refusal(refused.error)) }
                    }
                    legacyCSharp.save(legacyFolder)?.let { refused ->
                        return@execute fx.execute { onRefusedField(LEGACY_FOLDER); onError(messages.text(refused.message)) }
                    }
                    fx.execute {
                        onConnectionChanged()
                        onTrayChanged(edit.noVisibleTray)
                        onAppearanceChanged(edit.appearance)
                        messages.switchTo(UiLanguage(chosen))
                        onClose()
                    }
                }
                is UseCaseResult.Failure -> fx.execute { refusedField(saved.error); onError(text(saved.error)) }
            }
        }
    }

    private fun refusedField(error: UseCaseError) {
        if (error.code == ErrorCode.INVALID_SETTING) error.parameters.firstOrNull()?.let(onRefusedField)
    }

    /** DEC P2: INVALID_SETTING names the field by its German label instead of its name. */
    private fun text(error: UseCaseError): String {
        if (error.code != ErrorCode.INVALID_SETTING) return messages.text(error.message)
        val (field, minimum) = error.parameters
        return messages.text(error.code.messageKey, messages.text("settings.field.$field"), minimum)
    }

    private fun fill(view: SettingsView) {
        pollingSeconds.set(view.pollingInterval.toSeconds().toInt())
        safetyRescanOn.set(view.safetyRescanInterval != null)
        view.safetyRescanInterval?.let { safetyRescanMinutes.set(minutesRoundedUp(it)) }
        stabilitySeconds.set(view.stabilityPeriod.toSeconds().toInt())
        ignoredFiles.set(view.ignoredFiles)
        madeForKidsDefault.set(view.madeForKidsDefault)
        commandLine.set(view.endActions.commandLine)
        closeAppWhenCommandStarts.set(view.endActions.closeAppWhenCommandStarts)
        scriptPath.set(view.endActions.scriptPath)
        closeAppWhenScriptStarts.set(view.endActions.closeAppWhenScriptStarts)
        storedLanguage = view.language
        language.set(view.language ?: messages.locale.language)
        noVisibleTray.set(view.noVisibleTray)
        appearance.set(view.appearance)
    }

    private fun minutesRoundedUp(interval: Duration): Int = ((interval.toSeconds() + 59) / 60).toInt()

    companion object {
        /** The field name [onRefusedField] gives for a refused folder of Legacy C# Support. */
        const val LEGACY_FOLDER = "legacyCSharpFolder"
        private const val DEFAULT_RESCAN_MINUTES = 10

        /** The domain minimums in the units of the dialog (DEC Q30a, Q31b, Q151). */
        val MIN_POLLING_SECONDS = AutoUploaderSettings.MIN_POLLING_INTERVAL.toSeconds().toInt()
        val MIN_SAFETY_RESCAN_MINUTES = AutoUploaderSettings.MIN_SAFETY_RESCAN_INTERVAL.toMinutes().toInt()
        val MIN_STABILITY_SECONDS = AutoUploaderSettings.MIN_STABILITY_PERIOD.toSeconds().toInt()
    }
}
