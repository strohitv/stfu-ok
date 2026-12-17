package ink.stroh.stfuok.adapter.ui.speedlimit

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.BandwidthLimit
import javafx.event.ActionEvent
import javafx.scene.Parent
import javafx.scene.control.SpinnerValueFactory
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The speed limit row's view (DEC Q152, S1-S4): its texts, the number range and what a change does. */
class SpeedLimitControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val port = FakeBandwidthLimitPort()
    private val errors = mutableListOf<String>()
    private val views = FxmlViews(messages) { SpeedLimitController(SpeedLimitModel(port, messages, now, now)) { errors.add(it) } }

    private fun <T> withView(block: (Parent, SpeedLimitController) -> T): T = FxThread.run {
        val (root, controller) = views.loadWithController<SpeedLimitController>("speed-limit")
        block(root, controller)
    }

    /** DEC S3, S4: the old app's checkbox text and units; loading the view reads the limit. */
    @Test
    fun theRowShowsTheOldTextsAndTheCurrentLimit() {
        port.stored = BandwidthLimit(enabled = true, bytesPerSecond = 3_000_000)

        val shown = withView { _, controller ->
            listOf(
                controller.enabled.text, controller.enabled.isSelected, controller.number.editor.text,
                controller.unit.items.map(controller.unit.converter::toString), controller.unit.converter.toString(controller.unit.value),
            )
        }

        assertEquals(
            listOf(
                "Uploadgeschwindigkeit pro Job limitieren auf:", true, "3",
                listOf("kByte/s", "MByte/s", "GByte/s", "TByte/s"), "MByte/s",
            ),
            shown,
        )
        assertEquals(listOf("bandwidthLimit"), port.calls)
    }

    /** DEC Q152, S3: each control sets the limit at once; number and unit stay usable while the checkbox is off. */
    @Test
    fun eachControlSetsTheLimitAtOnce() {
        val usable = withView { _, controller ->
            val usable = listOf(controller.number.isDisabled, controller.unit.isDisabled)
            controller.number.valueFactory.value = 20
            controller.unit.value = SpeedUnit.KILO
            controller.enabled.fire()
            usable
        }

        assertEquals(listOf(false, false), usable)
        assertEquals(
            listOf(BandwidthLimit(false, 20_000_000), BandwidthLimit(false, 20_000), BandwidthLimit(true, 20_000)),
            port.set,
        )
    }

    /** DEC S3: a typed number counts on Enter within 1..99999; text that is no number goes back to the value. */
    @Test
    fun aTypedNumberCountsOnEnterAndOtherTextGoesBack() {
        val shown = withView { _, controller ->
            val factory = controller.number.valueFactory as SpinnerValueFactory.IntegerSpinnerValueFactory
            val editor = controller.number.editor
            editor.text = "250"
            editor.fireEvent(ActionEvent())
            editor.text = "abc"
            editor.fireEvent(ActionEvent())
            listOf(factory.min, factory.max, editor.text)
        }

        assertEquals(listOf(1, 99_999, "250"), shown)
        assertEquals(listOf(BandwidthLimit(false, 250_000_000)), port.set)
    }
}
