package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.api.SettingsJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * PS7a P7 (DEC Q309): the tab "Einstellungen": the settings the service changes while running, through the API, and
 * a new access key, which the host stores ([onAccessKeyRenewed], PS7b). Client calls on [worker], properties on [fx].
 */
class SettingsModel(
    private val client: PlaylistServiceClient,
    private val texts: WindowTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val connection: ConnectionModel,
    private val onAccessKeyRenewed: (String) -> Unit,
) {
    /** TRACE, DEBUG, INFO, WARN or ERROR. */
    val logLevel: StringProperty = SimpleStringProperty("")

    /** ASK or NEVER. */
    val setupQuestion: StringProperty = SimpleStringProperty("")
    val logLevelHint: StringProperty = SimpleStringProperty("")
    val setupQuestionHint: StringProperty = SimpleStringProperty("")

    /** Shows a text in a message box; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Shows an information; on the JavaFX thread. */
    var onInfo: (String) -> Unit = {}

    /** Asks a yes/no question; on the JavaFX thread. */
    var confirm: (String) -> Boolean = { false }

    private val errors = ErrorTexts(texts)
    private var shown: SettingsJson? = null

    /** "Neuen Zugangsschlüssel erstellen" (DEC Q278): the old key stops working at once, so it asks first. */
    fun renewAccessKey() {
        if (!confirm(texts.text("settings.renew.question"))) return
        worker.execute {
            val result = client.renewAccessKey()
            fx.execute {
                when (result) {
                    is ClientResult.Success -> {
                        onAccessKeyRenewed(result.value)
                        onInfo(texts.text("settings.renew.done"))
                    }
                    is ClientResult.Failure -> failed(result.error)
                }
            }
        }
    }

    fun load() = worker.execute {
        val result = client.settings()
        fx.execute { answered(result) }
    }

    /** "Speichern": only the fields that differ from what the service answered last. */
    fun save() {
        val before = shown ?: return
        val change = SettingsChangeJson(
            logLevel = logLevel.get().takeIf { it != before.logLevel },
            setupQuestion = setupQuestion.get().takeIf { it != before.setupQuestion },
        )
        if (change.logLevel == null && change.setupQuestion == null) return
        worker.execute {
            val result = client.changeSettings(change)
            fx.execute { answered(result) }
        }
    }

    private fun answered(result: ClientResult<SettingsJson>) = when (result) {
        is ClientResult.Success -> show(result.value)
        is ClientResult.Failure -> failed(result.error)
    }

    private fun show(settings: SettingsJson) {
        shown = settings
        logLevel.set(settings.logLevel)
        setupQuestion.set(settings.setupQuestion)
        logLevelHint.set(hint(settings.logLevelOverridden))
        setupQuestionHint.set(hint(settings.setupQuestionOverridden))
    }

    private fun hint(overridden: Boolean) = if (overridden) texts.text("settings.overridden") else ""

    private fun failed(error: ClientError) {
        connection.report(error)
        onError(errors.text(error))
    }
}
