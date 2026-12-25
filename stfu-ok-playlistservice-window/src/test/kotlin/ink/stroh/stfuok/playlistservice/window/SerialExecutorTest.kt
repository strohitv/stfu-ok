package ink.stroh.stfuok.playlistservice.window

import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS7a item 32, P6: the calls of one window run one after another, even on a host's pool of threads. */
class SerialExecutorTest {
    private val pool = Executors.newFixedThreadPool(4)

    @AfterTest
    fun stop() = pool.shutdownNow().let { }

    @Test
    fun aSlowCallDelaysTheNextAndTheyNeverOverlap() {
        val serial = SerialExecutor(pool)
        val release = CountDownLatch(1)
        val events = CopyOnWriteArrayList<String>()
        val done = CountDownLatch(2)

        serial.execute {
            events += "first started"
            release.await(10, TimeUnit.SECONDS)
            events += "first ended"
            done.countDown()
        }
        serial.execute {
            events += "second started"
            done.countDown()
        }
        // The second may not have started while the first waits; let the first go.
        assertEquals(listOf("first started"), waitFor(events, 1))
        release.countDown()

        assertTrue(done.await(10, TimeUnit.SECONDS))
        assertEquals(listOf("first started", "first ended", "second started"), events)
    }

    private fun waitFor(events: List<String>, size: Int): List<String> {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (events.size < size && System.nanoTime() < deadline) Thread.onSpinWait()
        return events.toList()
    }
}
