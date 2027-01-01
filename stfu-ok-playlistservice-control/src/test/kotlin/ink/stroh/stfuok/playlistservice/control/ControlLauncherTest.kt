package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Properties
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q302, X2: one control program per folder; a second start shows the running one and ends with exit code 0. */
class ControlLauncherTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun aSecondStartShowsTheRunningProgramAndEndsWithoutStarting() {
        val shown = LinkedBlockingQueue<String>()
        val started = mutableListOf<String>()
        val exits = mutableListOf<Int>()
        val args = arrayOf("--stfuok.control.folder=$folder")

        val first = ControlLauncher.launch(args, Properties(), onShow = { shown += "first" }, exit = { exits += it }) { started += "first" }
        ControlLauncher.launch(args, Properties(), onShow = { shown += "second" }, exit = { exits += it }) { started += "second" }

        assertEquals(listOf("first"), started)
        assertEquals(listOf(0), exits)
        assertEquals("first", shown.poll(10, TimeUnit.SECONDS))
        first?.close()
    }
}
