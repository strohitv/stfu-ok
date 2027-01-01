package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.testkit.TaskbarProgressContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import java.util.UUID

/** TaskbarProgressContract for the native Windows path on a real window (AC2b test 8); Windows only. */
@EnabledOnOs(OS.WINDOWS)
class WindowsTaskbarContractIT : TaskbarProgressContract() {
    private val title = "stfu-ok taskbar contract ${UUID.randomUUID()}"
    private val window = TestWindows.open(title, visible = true)
    private val native = NativeWindowsTaskbar()

    override val port = WindowsTaskbarProgress(native, NativeWindowFinder::find, Runnable::run).also { it.attachWindowTitled(title) }

    override fun breakTheFeature() {
        native.close()
        TestWindows.destroy(window)
    }

    @AfterEach
    fun close() {
        native.close()
        TestWindows.destroy(window)
    }
}
