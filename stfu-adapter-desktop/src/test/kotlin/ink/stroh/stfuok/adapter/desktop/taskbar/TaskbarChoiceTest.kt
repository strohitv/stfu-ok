package ink.stroh.stfuok.adapter.desktop.taskbar

import java.awt.Taskbar
import java.util.ResourceBundle
import java.util.function.Supplier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/** The taskbar adapter is chosen once at startup (spec/08, DEC G5); AWT is never asked in a headless mode. */
class TaskbarChoiceTest {

    private class RecordingLogger : System.Logger {
        val lines = mutableListOf<String>()
        override fun getName() = "test"
        override fun isLoggable(level: System.Logger.Level) = true
        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, msg: String?, thrown: Throwable?) {
            lines += "$level $msg"
        }

        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, format: String?, vararg params: Any?) {
            lines += "$level ${java.text.MessageFormat.format(format, *params)}"
        }

        override fun log(level: System.Logger.Level, msgSupplier: Supplier<String>) {
            lines += "$level ${msgSupplier.get()}"
        }
    }

    private val log = RecordingLogger()

    private fun choose(
        os: String,
        desktopMode: Boolean = true,
        headless: Boolean = false,
        supports: (Taskbar.Feature) -> Boolean = { true },
        bus: () -> Result<String> = { Result.success("bus") },
    ) = TaskbarChoice.choose(os, desktopMode, headless, supports, bus, log)

    private val noAwt: (Taskbar.Feature) -> Boolean = { fail("AWT was asked") }
    private val noBus: () -> Result<String> = { fail("the bus was opened") }

    @Test
    fun aRunModeOtherThanDesktopShowsNothingWithoutAskingAwtOrTheBus() {
        assertEquals(TaskbarChoice.None("not the desktop run mode"), choose("Windows 11", desktopMode = false, supports = noAwt, bus = noBus))
    }

    @Test
    fun aHeadlessJvmShowsNothingWithoutAskingAwtOrTheBus() {
        assertEquals(TaskbarChoice.None("headless JVM"), choose("Linux", headless = true, supports = noAwt, bus = noBus))
    }

    @Test
    fun windowsUsesTheWindowProgressWhenSupported() {
        val asked = mutableListOf<Taskbar.Feature>()

        val choice = choose("Windows 11", supports = { asked += it; true }, bus = noBus)

        assertEquals(TaskbarChoice.Window, choice)
        assertEquals(listOf(Taskbar.Feature.PROGRESS_VALUE_WINDOW, Taskbar.Feature.PROGRESS_STATE_WINDOW), asked)
    }

    @Test
    fun windowsWithoutWindowProgressShowsNothing() {
        assertEquals(TaskbarChoice.None("the taskbar has no window progress"), choose("Windows 11", supports = { false }))
    }

    @Test
    fun macOsUsesTheDockProgressWhenSupported() {
        val asked = mutableListOf<Taskbar.Feature>()

        val choice = choose("Mac OS X", supports = { asked += it; true }, bus = noBus)

        assertEquals(TaskbarChoice.Dock, choice)
        assertEquals(listOf(Taskbar.Feature.PROGRESS_VALUE), asked)
    }

    @Test
    fun macOsWithoutDockProgressShowsNothing() {
        assertEquals(TaskbarChoice.None("the dock has no progress"), choose("Mac OS X", supports = { false }))
    }

    /** java.awt.Taskbar works on Linux only under Unity with libunity, so it is not asked (DEC G4). */
    @Test
    fun linuxUsesTheLauncherSignalOnTheSessionBus() {
        assertEquals(TaskbarChoice.Launcher("bus"), choose("Linux", supports = noAwt))
    }

    @Test
    fun linuxWithoutASessionBusShowsNothing() {
        val choice = choose("Linux", bus = { Result.failure(IllegalStateException("no bus")) })

        assertEquals(TaskbarChoice.None("no session bus: no bus"), choice)
    }

    @Test
    fun anAwtErrorWhileAskingShowsNothing() {
        val choice = choose("Windows 11", supports = { throw UnsupportedOperationException("no taskbar") })

        assertEquals(TaskbarChoice.None("the taskbar cannot be asked: no taskbar"), choice)
    }

    @Test
    fun theChoiceIsLoggedOnce() {
        choose("Linux")
        choose("Linux", headless = true)

        assertEquals(
            listOf(
                "INFO Taskbar progress through the Unity launcher entry on the session bus",
                "INFO Taskbar progress is off: headless JVM",
            ),
            log.lines,
        )
    }
}
