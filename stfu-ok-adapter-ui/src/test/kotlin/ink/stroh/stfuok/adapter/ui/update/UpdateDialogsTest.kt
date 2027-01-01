package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.run.RecordingRunControl
import ink.stroh.stfuok.core.port.inbound.UpdateOffer
import javafx.stage.Stage
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Update verfügbar" (old W13, DEC W3): the offer, "Installieren" with the download state, "Später". */
class UpdateDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val updates = FakeUpdatePort().apply { offer = UpdateOffer("1.3.0", mapOf("de" to ReleaseNotes("<p>Neu</p>", null)), installable = true) }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<UpdateController>()
    private val exits = mutableListOf<String>()
    private val dialogs = UpdateDialogs(
        FxmlViews(messages) { UpdateController().also { controllers += it } },
        messages,
        UpdateModel(updates, RecordingRunControl(), FakeEventPort(), messages, now, now),
        browser = {},
        exit = { exits += "exit" },
        askTiming = { null },
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theOfferIsShownInstalledAndClosedWithLater() {
        val states = FxThread.run {
            dialogs.start(null)
            val stage = stages.single()
            val controller = controllers.single()
            val offered = listOf(
                stage.title, controller.versionText.text, "${controller.installButton.isVisible}", "${controller.downloadPageButton.isVisible}",
                "${controller.progress.isVisible}",
            )
            controller.installButton.fire()
            val installing = listOf(controller.status.text, "${controller.progress.isVisible}", "${controller.installButton.isVisible}")
            controller.laterButton.fire()
            offered + installing + "${stage.isShowing}"
        }

        assertEquals(
            listOf(
                "Update verfügbar", "Version 1.3.0 ist verfügbar.", "true", "false", "false",
                "Update wird heruntergeladen ...", "true", "false", "false",
            ),
            states,
        )
        assertEquals(listOf("check", "install 1.3.0 NOW"), updates.calls)
    }

    /** BUG6 test 2 (DEC "Answers to the BUG6 questions", Q404): the offer at start blocks the main window. */
    @Test
    fun theOfferIsModalOverTheOwnerGivenToTheStart() {
        val (owner, shown) = FxThread.run {
            val owner = Stage().apply { show() }
            dialogs.start(owner)
            val stage = stages.single()
            (owner to listOf(stage.owner, stage.modality)).also { stage.hide(); owner.hide() }
        }

        assertEquals(listOf(owner, javafx.stage.Modality.WINDOW_MODAL), shown)
    }

    /** DEC X5, Z8: a language switch closes the shown offer and opens it again in the new language; the offer stays. */
    @Test
    fun aLanguageSwitchShowsTheOfferAgainInTheNewLanguage() {
        val windows = FxThread.run {
            dialogs.start(null)
            messages.switchTo(UiLanguage("en"))
            stages.map { it.title to it.isShowing } + (controllers.last().versionText.text to true)
        }

        assertEquals(listOf("Update verfügbar" to false, "Update available" to true, "Version 1.3.0 is available." to true), windows)
    }

    /** An update dialog whose events the test sends, for an offer that can or cannot be installed here. */
    private fun dialogsWith(events: FakeEventPort, installable: Boolean) = UpdateDialogs(
        FxmlViews(messages) { UpdateController().also { controllers += it } },
        messages,
        UpdateModel(
            FakeUpdatePort().apply { offer = UpdateOffer("1.3.0", mapOf("de" to ReleaseNotes("<p>Neu</p>", null)), installable = installable) },
            RecordingRunControl(), events, messages, now, now,
        ),
        browser = {},
        exit = {},
        askTiming = { null },
        stages = { Stage().also { stages += it } },
    )

    /** KB3 tests 13 and 16: Enter "Installieren", Strg+G "Erneut versuchen", Strg+O "Zur Download-Seite", Esc "Später", each only while shown. */
    @Test
    fun theKeysOfTheDialog() {
        val events = FakeEventPort()
        val fired = FxThread.run {
            dialogsWith(events, installable = true).start(null)
            val scene = stages.last().scene
            ink.stroh.stfuok.keys.KeyProbe.run {
                val offered = fired(
                    scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.G), shortcut(javafx.scene.input.KeyCode.O),
                    key(javafx.scene.input.KeyCode.ESCAPE),
                )
                events.publish(ink.stroh.stfuok.core.port.inbound.Event(ink.stroh.stfuok.core.port.inbound.EventType.UPDATE_FAILED, "update", null, 1, java.time.Instant.EPOCH, emptyMap()))
                val failed = fired(scene, shortcut(javafx.scene.input.KeyCode.G))
                stages.last().hide()
                dialogsWith(FakeEventPort(), installable = false).start(null)
                val elsewhere = fired(stages.last().scene, shortcut(javafx.scene.input.KeyCode.O), key(javafx.scene.input.KeyCode.ENTER))
                stages.last().hide()
                offered + failed + elsewhere
            }
        }

        assertEquals(listOf("installButton", "-", "-", "laterButton", "retryButton", "downloadPageButton", "-"), fired)
    }

    /** AC7 test 24 (P8): the offer's notes in the area; "Im Browser öffnen" opens the shown language's page; hidden without notes. */
    @Test
    fun theBrowserButtonOpensTheOffersPageAndIsHiddenWithoutNotes() {
        val opened = mutableListOf<String>()
        fun dialogsFor(offer: UpdateOffer) = UpdateDialogs(
            FxmlViews(messages) { UpdateController().also { controllers += it } },
            messages,
            UpdateModel(FakeUpdatePort().apply { this.offer = offer }, RecordingRunControl(), FakeEventPort(), messages, now, now),
            browser = { opened += it },
            exit = {},
            askTiming = { null },
            stages = { Stage().also { stages += it } },
        )
        val notes = mapOf("en" to ReleaseNotes("# New", "https://example.org/en.md"), "de" to ReleaseNotes("# Neu", "https://example.org/de.md"))
        val shown = FxThread.run {
            dialogsFor(UpdateOffer("1.3.0", notes, installable = true)).start(null)
            dialogsFor(UpdateOffer("1.3.1", emptyMap(), installable = true)).start(null)
            val (with, without) = controllers
            with.browserButton.fire()
            stages.forEach(Stage::hide)
            listOf((with.notesBox.children.single() as NotesView).area.text, with.browserButton.text, with.browserButton.isVisible, without.browserButton.isVisible, without.browserButton.isManaged)
        }

        assertEquals(listOf("Neu", "Im Browser öffnen", true, false, false), shown)
        assertEquals(listOf("https://example.org/de.md"), opened)
    }
}
