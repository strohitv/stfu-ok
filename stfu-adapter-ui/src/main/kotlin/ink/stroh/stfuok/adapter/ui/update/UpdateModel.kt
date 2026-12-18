package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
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

    /** The release notes of the offer (HTML), German if published, else the first ones. */
    val notes: StringProperty = SimpleStringProperty("")

    /** False for an offer that only points to the release (DEC J3): "Zur Download-Seite" instead of "Installieren". */
    val installable: BooleanProperty = SimpleBooleanProperty(false)

    /** Opens a link in the browser; on the JavaFX thread. */
    var onLink: (String) -> Unit = {}

    /** Shows the offer dialog; on the JavaFX thread. */
    var onOffer: () -> Unit = {}

    private var offer: UpdateOffer? = null

    /** Checks for an update; nothing is shown without an offer or when the check fails (DEC Q66). */
    fun start() = core.execute {
        val found = (updates.check(caller) as? UseCaseResult.Success)?.value ?: return@execute
        fx.execute {
            offer = found
            versionText.set(messages.text("update.available", found.version))
            notes.set(found.releaseNotes["de"] ?: found.releaseNotes.values.firstOrNull().orEmpty())
            installable.set(found.installable)
            onOffer()
        }
    }

    /** "Zur Download-Seite". JavaFX thread. */
    fun openDownloadPage() {
        offer?.link?.let(onLink)
    }
}
