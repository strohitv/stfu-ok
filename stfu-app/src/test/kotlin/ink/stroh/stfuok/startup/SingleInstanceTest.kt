package ink.stroh.stfuok.startup

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229, X2: the first start keeps the lock and listens; a second start tells it "show" and does not start. */
class SingleInstanceTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun aSecondStartShowsTheFirst() {
        val shown = LinkedBlockingQueue<String>()
        val first = SingleInstance(folder).claim { shown += "first" }
        val second = SingleInstance(folder).claim { shown += "second" }

        assertEquals(true, first != null)
        assertEquals(null, second)
        assertEquals("first", shown.poll(10, TimeUnit.SECONDS))
        first?.close()
    }

    /** main(): the first start runs the app; a later one ends with exit code 0 without starting it. */
    @Test
    fun theLauncherStartsOnlyTheFirstInstance() {
        val started = mutableListOf<String>()
        val exits = mutableListOf<Int>()
        val claim = SingleInstance(folder).claim { }

        Launcher.launch(arrayOf(), java.util.Properties(), instance = { SingleInstance(folder).claim { } }, exit = { exits += it }) { started += "second" }
        claim?.close()
        Launcher.launch(arrayOf(), java.util.Properties(), instance = { SingleInstance(folder).claim { } }, exit = { exits += it }) { started += "third" }

        assertEquals(listOf("third"), started)
        assertEquals(listOf(0), exits)
    }
}
