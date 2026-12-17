package ink.stroh.stfuok.adapter.ui.speedlimit

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The speed limit row under the queue (DEC Q152, S1-S3): read once at start, every change set at once. Port calls run
 * on the core executor, property changes and reports on the JavaFX one; both executors run at once and mark where.
 */
class SpeedLimitModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val port = FakeBandwidthLimitPort { where == "core" }
    private val reported = mutableListOf<String>()
    private val filled = mutableListOf<String>()
    private val denied = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))

    private fun model() = SpeedLimitModel(port, messages, marking("core"), marking("fx")).apply {
        onError = { reported += "$where $it" }
        enabled.addListener { _, _, _ -> filled += where }
    }

    private fun shown(model: SpeedLimitModel) = Triple(model.enabled.get(), model.number.get(), model.unit.get())

    @Test
    fun startReadsTheLimitOnTheCoreAndFillsTheRowOnTheJavaFxThread() {
        port.stored = BandwidthLimit(enabled = true, bytesPerSecond = 1_500_000)
        val model = model()

        model.start()

        assertEquals(listOf("bandwidthLimit"), port.calls)
        assertEquals(Triple(true, 1500, SpeedUnit.KILO), shown(model))
        assertEquals(listOf("fx"), filled)
    }

    /** DEC Q38, Q152: ticking the checkbox sets the limit of number and unit at once, on the core executor. */
    @Test
    fun tickingTheCheckboxSetsTheLimitAtOnce() {
        port.stored = BandwidthLimit(enabled = false, bytesPerSecond = 3_000_000)
        val model = model()
        model.start()

        model.enabled.set(true)

        assertEquals(listOf("bandwidthLimit", "setBandwidthLimit"), port.calls)
        assertEquals(listOf(BandwidthLimit(enabled = true, bytesPerSecond = 3_000_000)), port.set)
        assertEquals(listOf(CallerContext.LOCAL_DESKTOP, CallerContext.LOCAL_DESKTOP), port.callers)
    }

    /** DEC S3: number and unit work while the checkbox is off, as in the old app; unticking keeps the bytes. */
    @Test
    fun changingNumberAndUnitSetsTheLimitAlsoWhileOff() {
        port.stored = BandwidthLimit(enabled = true, bytesPerSecond = 3_000_000)
        val model = model()
        model.start()

        model.enabled.set(false)
        model.number.set(250)
        model.unit.set(SpeedUnit.KILO)

        assertEquals(List(3) { "setBandwidthLimit" }, port.calls.drop(1))
        assertEquals(
            listOf(BandwidthLimit(false, 3_000_000), BandwidthLimit(false, 250_000_000), BandwidthLimit(false, 250_000)),
            port.set,
        )
    }

    /** A refused change shows the German error on the JavaFX thread and the row shows the current limit again. */
    @Test
    fun aRefusedChangeShowsTheErrorAndTheCurrentLimit() {
        port.stored = BandwidthLimit(enabled = false, bytesPerSecond = 2_000_000)
        val model = model()
        model.start()
        port.setRefusal = denied

        model.number.set(7)

        assertEquals(listOf("bandwidthLimit", "setBandwidthLimit", "bandwidthLimit"), port.calls)
        assertEquals(listOf("fx " + messages.text(denied.message)), reported)
        assertEquals(Triple(false, 2, SpeedUnit.MEGA), shown(model))
        assertEquals(emptyList(), port.set)
    }

    /** A failed read shows the German error; the row keeps the old app's start: off, 1 MByte/s (DEC Q36, S3). */
    @Test
    fun aFailedReadShowsTheErrorAndKeepsTheDefaults() {
        port.readRefusal = denied
        val model = model()

        model.start()

        assertEquals(listOf("fx " + messages.text(denied.message)), reported)
        assertEquals(Triple(false, 1, SpeedUnit.MEGA), shown(model))
        assertEquals(listOf("bandwidthLimit"), port.calls)
    }
}
