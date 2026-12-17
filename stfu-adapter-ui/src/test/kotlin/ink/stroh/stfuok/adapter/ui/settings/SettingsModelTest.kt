package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.SettingsView
import java.time.Duration
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * One settings dialog (DEC Q151, P6, P7): read on open, save, cancel. Port calls run on the core executor, property
 * changes and reports on the JavaFX one; both executors run at once and mark where.
 */
class SettingsModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val port = FakeSettingsPort { where == "core" }
    private val reported = mutableListOf<String>()

    private fun model() = SettingsModel(port, messages, marking("core"), marking("fx")).apply {
        onOpen = { reported += "$where open" }
        onError = { reported += "$where $it" }
        onClose = { reported += "$where close" }
    }

    /** DEC P6: seconds, minutes (rounded up), the rescan switch, the ignore list and the made-for-kids default. */
    @Test
    fun openingReadsTheSettingsAndFillsTheFields() {
        port.stored = SettingsView(Duration.ofSeconds(30), Duration.ofSeconds(150), Duration.ofSeconds(7), "*.part", madeForKidsDefault = true)
        val model = model()

        model.open()

        assertEquals(listOf("settings"), port.calls)
        assertEquals(
            listOf<Any>(30, true, 3, 7, "*.part", true),
            listOf<Any>(
                model.pollingSeconds.get(), model.safetyRescanOn.get(), model.safetyRescanMinutes.get(), model.stabilitySeconds.get(),
                model.ignoredFiles.get(), model.madeForKidsDefault.get(),
            ),
        )
        assertEquals(listOf("fx open"), reported)
    }

    /** DEC P6: with the rescan off the minutes stay at the default of 10. */
    @Test
    fun aSwitchedOffRescanKeepsTenMinutes() {
        port.stored = port.stored.copy(safetyRescanInterval = null)
        val model = model()

        model.open()

        assertEquals(false to 10, model.safetyRescanOn.get() to model.safetyRescanMinutes.get())
    }
}
