package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.paths.FakeRunControlPort
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Veröffentlichungsstartzeiten wählen" (old W9, DEC Q185): modal; "Start" gives the choices, "Abbrechen" none. */
class StartTimesDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val runs = FakeRunControlPort().apply {
        startTimeRows = UseCaseResult.Success(
            listOf(DirectoryStartTimes(WatchPathId(1), "/vlog", false, emptyList(), LocalDateTime.parse("2026-12-17T11:00"), AccountId("UC1"))),
        )
    }
    private val clock = Clock.fixed(Instant.parse("2026-12-17T09:20:00Z"), ZoneId.of("Europe/Berlin"))
    private val stages = mutableListOf<Stage>()
    private val chosen = mutableListOf<StartChoices>()
    private val controllers = mutableListOf<StartTimesController>()
    private val dialogs = StartTimesDialogs(
        FxmlViews(messages) { StartTimesController().also { controllers += it } },
        messages,
        { StartTimesModel(runs, FakeAccountPort(), messages, clock, now, now) },
        showError = {},
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun startGivesTheChoicesAndCancelGivesNothing() {
        val states = FxThread.run {
            dialogs.open(null) { chosen += it }
            val stage = stages.single()
            val controller = controllers.single()
            val opened = listOf(stage.title, "${stage.modality}", "${stage.isShowing}", controller.global.title.text, "${controller.paths.children.size}")
            (controller.paths.children.single() as StartTimeSettings).uploadPrivate.isSelected = true
            controller.startButton.fire()
            val afterStart = stage.isShowing
            dialogs.open(null) { chosen += it }
            val second = stages.last()
            controllers.last().cancelButton.fire()
            opened + listOf("$afterStart", "${second.isShowing}")
        }

        assertEquals(
            listOf("Veröffentlichungsstartzeiten wählen", "${Modality.WINDOW_MODAL}", "true", "Für alle nicht eingestellten Pfade:", "1", "false", "false"),
            states,
        )
        assertEquals(listOf(StartChoices(emptySet(), mapOf(WatchPathId(1) to StartOptions(uploadPrivate = true)), StartOptions(startDate = LocalDateTime.parse("2026-12-17T11:00")))), chosen)
    }

    /** KB3 tests 9 and 16: Enter and Strg+S "Start", Esc "Abbrechen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null) {}
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(stages.single().scene, key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE))
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("startButton", "startButton", "cancelButton"), fired)
    }
}
