package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.run.RecordingRunControl
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.InstallTiming
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The update offer (old W13, ADD 10, DEC Q62-Q66, W3). Port calls on the core executor, properties on the JavaFX one. */
class UpdateModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val updates = FakeUpdatePort { where == "core" }
    private val runs = RecordingRunControl { where == "core" }
    private val events = FakeEventPort { where == "core" }
    private val model = UpdateModel(updates, runs, events, messages, marking("core"), marking("fx"))
    private val opened = mutableListOf<String>()

    init {
        model.onOffer = { opened += where }
    }

    /** DEC W3: checked at start; an offer opens the dialog, none or a failed check shows nothing (Q66). */
    @Test
    fun anOfferAtStartOpensTheDialog() {
        updates.checkRefusal = UseCaseError(ErrorCode.UPDATE_DOWNLOAD_FAILED)
        model.start()
        updates.checkRefusal = null
        model.start()
        updates.offer = UpdateOffer("1.3.0", mapOf("de" to ReleaseNotes("<p>Neu</p>", null)), installable = true)

        model.start()

        assertEquals(listOf("fx"), opened)
        assertEquals(listOf("Version 1.3.0 ist verfügbar.", "<p>Neu</p>"), listOf(model.versionText.get(), model.notes.get()))
    }

    /** DEC X3, Q243: the notes in the app's language, else the German ones. */
    @Test
    fun theNotesFollowTheLanguage() {
        val english = UpdateModel(updates, runs, events, UiMessages.load(UiLanguage("en"), UiMessages.BASE_NAME), marking("core"), marking("fx"))
        updates.offer = UpdateOffer("1.3.0", mapOf("de" to ReleaseNotes("<p>Neu</p>", null), "en" to ReleaseNotes("<p>New</p>", null)), installable = true)
        english.start()
        val withEnglish = english.notes.get()
        updates.offer = UpdateOffer("1.3.1", mapOf("fr" to ReleaseNotes("<p>Nouveau</p>", null), "de" to ReleaseNotes("<p>Neu</p>", null)), installable = true)

        english.start()

        assertEquals(listOf("<p>New</p>", "<p>Neu</p>"), listOf(withEnglish, english.notes.get()))
    }

    /** DEC X5: after a language switch the offer's version text and notes are in the new language. */
    @Test
    fun theOfferFollowsALanguageSwitch() {
        updates.offer = UpdateOffer("1.3.0", mapOf("de" to ReleaseNotes("<p>Neu</p>", null), "en" to ReleaseNotes("<p>New</p>", null)), installable = true)
        model.start()

        messages.switchTo(UiLanguage("en"))

        assertEquals(listOf("Version 1.3.0 is available.", "<p>New</p>"), listOf(model.versionText.get(), model.notes.get()))
    }

    /** DEC J3, W3: a link-only offer cannot be installed; "Zur Download-Seite" hands its link to the browser. */
    @Test
    fun aLinkOnlyOfferPointsToTheDownloadPage() {
        val links = mutableListOf<String>()
        model.onLink = { links += it }
        updates.offer = UpdateOffer("1.3.0", emptyMap(), installable = false, link = "https://example.org/releases/1.3.0")
        model.start()
        val installable = model.installable.get()

        model.openDownloadPage()

        assertEquals(false, installable)
        assertEquals(listOf("https://example.org/releases/1.3.0"), links)
    }

    /** DEC Q62: without a run it installs now; while uploads run it asks: now, after the uploads, or not at all. */
    @Test
    fun installingAsksWhileUploadsRun() {
        updates.offer = UpdateOffer("1.3.0", emptyMap(), installable = true)
        model.start()
        val answers = ArrayDeque(listOf(InstallTiming.AFTER_UPLOADS, null))
        model.askTiming = { opened += "ask $where"; answers.removeFirst() }

        model.install()
        runs.status = RunStatus(RunState.QUEUE_ONLY)
        model.install()
        model.install()

        assertEquals(listOf("install 1.3.0 NOW", "install 1.3.0 AFTER_UPLOADS"), updates.calls.filter { it.startsWith("install") })
        assertEquals(listOf("fx", "ask fx", "ask fx"), opened)
    }

    private fun publish(type: EventType, data: Map<String, String> = emptyMap()) =
        marking("core").execute { events.publish(Event(type, "update", null, 1, Instant.EPOCH, data)) }

    private fun state() = "${model.status.get()} | downloading=${model.downloading.get()} pending=${model.pending.get()} failed=${model.failed.get()}"

    /** DEC W3: the download, an install waiting for the uploads (which can be cancelled) and a failure with "Erneut versuchen". */
    @Test
    fun theDialogFollowsTheDownload() {
        updates.offer = UpdateOffer("1.3.0", emptyMap(), installable = true)
        model.start()
        model.install()
        val downloading = state()
        publish(EventType.UPDATE_PENDING, mapOf("version" to "1.3.0"))
        val pending = state()
        model.cancelPending()
        val cancelled = state()
        model.install()
        publish(EventType.UPDATE_FAILED, mapOf("version" to "1.3.0", "code" to "UPDATE_VERIFICATION_FAILED"))

        assertEquals("Update wird heruntergeladen ... | downloading=true pending=false failed=false", downloading)
        assertEquals("Das Update wird nach den Uploads installiert. | downloading=false pending=true failed=false", pending)
        assertEquals(" | downloading=false pending=false failed=false", cancelled)
        assertEquals("${messages.text("error.updateVerificationFailed")} | downloading=false pending=false failed=true", state())
        assertEquals(listOf("install 1.3.0 NOW", "cancelPendingInstall", "install 1.3.0 NOW"), updates.calls.filter { it != "check" })
    }

    /** DEC Q64, W3: once the installer has the update, the app closes like "Beenden". */
    @Test
    fun theAppClosesWhenTheInstallerHasTheUpdate() {
        val exits = mutableListOf<String>()
        model.onExit = { exits += where }
        model.start()

        publish(EventType.UPDATE_HANDED_OVER, mapOf("version" to "1.3.0"))

        assertEquals(listOf("fx"), exits)
    }
}
