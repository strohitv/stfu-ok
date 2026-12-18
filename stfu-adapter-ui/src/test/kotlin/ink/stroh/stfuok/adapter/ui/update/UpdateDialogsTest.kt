package ink.stroh.stfuok.adapter.ui.update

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
    private val updates = FakeUpdatePort().apply { offer = UpdateOffer("1.3.0", mapOf("de" to "<p>Neu</p>"), installable = true) }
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
}
