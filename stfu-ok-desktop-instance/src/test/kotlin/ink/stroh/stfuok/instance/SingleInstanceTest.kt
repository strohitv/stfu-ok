package ink.stroh.stfuok.instance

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
}
