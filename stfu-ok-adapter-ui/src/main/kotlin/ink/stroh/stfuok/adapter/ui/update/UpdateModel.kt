package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.InstallTiming
import ink.stroh.stfuok.core.port.inbound.InstallUpdate
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The update offer (old W13, ADD 10, DEC Q62-Q66, W3): checked once at start; an offer shows the dialog, which installs
 * it or points to the download page and follows the download. Port calls run on [core], the properties change on [fx].
 */
class UpdateModel(
    private val updates: UpdatePort,
    private val runs: RunControlPort,
    private val events: EventPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** "Version {0} ist verfügbar." */
    val versionText: StringProperty = SimpleStringProperty("")

    /** The release notes of the offer (Markdown, DEC Q397), in the UI language if published, else German, else the first ones. */
    val notes: StringProperty = SimpleStringProperty("")

    /** Where a browser shows those notes, or null. */
    val notesPage: StringProperty = SimpleStringProperty(null)

    /** False for an offer that only points to the release (DEC J3): "Zur Download-Seite" instead of "Installieren". */
    val installable: BooleanProperty = SimpleBooleanProperty(false)

    /** The download state (DEC W3): a text, and which buttons apply. */
    val status: StringProperty = SimpleStringProperty("")
    val downloading: BooleanProperty = SimpleBooleanProperty(false)
    val pending: BooleanProperty = SimpleBooleanProperty(false)
    val failed: BooleanProperty = SimpleBooleanProperty(false)

    /** Closes the app (like "Beenden"); on the JavaFX thread. */
    var onExit: () -> Unit = {}

    /** Opens a link in the browser; on the JavaFX thread. */
    var onLink: (String) -> Unit = {}

    /** Asks the Q62 question while uploads run; null cancels. On the JavaFX thread. */
    var askTiming: () -> InstallTiming? = { null }

    /** Shows the offer dialog; on the JavaFX thread. */
    var onOffer: () -> Unit = {}

    private var offer: UpdateOffer? = null

    init {
        // DEC X5: the texts of a shown offer follow a language switch (on the JavaFX thread, as the switch).
        messages.onSwitch { offer?.let(::showTexts) }
    }

    /** Checks for an update; nothing is shown without an offer or when the check fails (DEC Q66). */
    fun start() = core.execute {
        events.subscribe(caller, Duration.ZERO, ::onEvent)
        val found = (updates.check(caller) as? UseCaseResult.Success)?.value ?: return@execute
        fx.execute {
            offer = found
            showTexts(found)
            installable.set(found.installable)
            onOffer()
        }
    }

    private fun showTexts(found: UpdateOffer) {
        versionText.set(messages.text("update.available", found.version))
        val shown = found.releaseNotes[messages.locale.language] ?: found.releaseNotes["de"] ?: found.releaseNotes.values.firstOrNull()
        notes.set(shown?.text.orEmpty())
        notesPage.set(shown?.page)
    }

    /** "Installieren" (and "Erneut versuchen"): now, or as answered while uploads run (DEC Q62). JavaFX thread. */
    fun install() {
        val version = offer?.version ?: return
        core.execute {
            val running = (runs.status(caller) as? UseCaseResult.Success)?.value?.state.let { it != null && it != RunState.STOPPED }
            fx.execute {
                val timing = if (running) askTiming() ?: return@execute else InstallTiming.NOW
                show(messages.text("update.downloading"), downloading = true)
                core.execute { updates.install(caller, InstallUpdate(version, timing)) }
            }
        }
    }

    /** "Installation abbrechen": the waiting update is dropped (DEC Q62). JavaFX thread. */
    fun cancelPending() {
        show("")
        core.execute { updates.cancelPendingInstall(caller) }
    }

    /** On the core executor. */
    private fun onEvent(event: Event) {
        when (event.type) {
            EventType.UPDATE_HANDED_OVER -> fx.execute { onExit() }
            EventType.UPDATE_PENDING -> fx.execute { show(messages.text("update.pending"), pending = true) }
            EventType.UPDATE_FAILED -> {
                val code = ErrorCode.entries.firstOrNull { it.name == event.data["code"] } ?: ErrorCode.UPDATE_INSTALL_FAILED
                fx.execute { show(messages.text(code.messageKey), failed = true) }
            }
            else -> {}
        }
    }

    private fun show(text: String, downloading: Boolean = false, pending: Boolean = false, failed: Boolean = false) {
        status.set(text)
        this.downloading.set(downloading)
        this.pending.set(pending)
        this.failed.set(failed)
    }

    /** "Zur Download-Seite". JavaFX thread. */
    /** "Im Browser öffnen" (DEC Q397): the shown notes' page. */
    fun openNotesPage() {
        notesPage.get()?.let(onLink)
    }

    fun openDownloadPage() {
        offer?.link?.let(onLink)
    }
}
