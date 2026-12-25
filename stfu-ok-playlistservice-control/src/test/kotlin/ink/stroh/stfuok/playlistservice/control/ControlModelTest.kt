package ink.stroh.stfuok.playlistservice.control

import java.time.Duration
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The control program's window model (PS7c): the state line of the service and its actions. */
class ControlModelTest {
    private val direct = Executor { it.run() }
    private val ticker = ManualTicker()
    private var state: LocalServiceState = LocalServiceState.Stopped
    private var target: ServiceTarget = ServiceTarget.Local(java.nio.file.Path.of("service"))
    private val model = ControlModel(ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }) { state }

    @Test
    fun whileShownTheStateIsCheckedEveryTenSeconds() {
        model.shown()
        val first = model.state.get()
        state = LocalServiceState.Running("1.2.3")
        ticker.tick()
        val periods = ticker.periods
        model.hidden()

        assertEquals(listOf("läuft nicht", "läuft (Version 1.2.3)"), listOf(first, model.state.get()))
        assertEquals(listOf(Duration.ofSeconds(10)), periods)
        assertEquals(emptyList(), ticker.periods)
    }

    @Test
    fun startStopAndTheLogFolderAreOfferedOnlyForTheServiceOnThisComputer() {
        model.refresh()
        val local = model.localActions.get()
        target = ServiceTarget.Other("playlists.example.org", null, OtherServiceKey { error("not used") })

        model.refresh()

        assertEquals(true to false, local to model.localActions.get())
    }
}
