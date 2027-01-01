package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
import ink.stroh.stfuok.testkit.RecordingLogger
import ink.stroh.stfuok.testkit.TaskbarProgressContract
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC2b test 4: the Windows path where its native setup fails (Linux and macOS here; on Windows no window has the
 * title) never throws, and the failure is logged once.
 */
class SystemTaskbarWindowPathTest : TaskbarProgressContract() {
    private val executor = Executors.newSingleThreadExecutor()
    private val log = RecordingLogger()

    override val port = SystemTaskbarProgress(TaskbarChoice.Window, "stfu-ok.desktop", executor, log).also { it.attach("stfu-ok: a window nobody shows") }

    override fun breakTheFeature() = port.close()

    override fun settle() {
        if (!executor.isShutdown) executor.submit {}.get(10, TimeUnit.SECONDS)
    }

    @Test
    fun theFailureIsLoggedOnce() {
        port.setState(TaskbarState.NORMAL)
        port.setProgress(0.5)
        port.attach("stfu-ok: a window nobody shows")
        settle()

        assertEquals(1, log.entries.count { it.startsWith("WARNING Taskbar progress failed (window)") }, log.entries.toString())
    }
}
