package ink.stroh.stfuok.playlistservice.app.engine

import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS5 test 10 (P10): use-case calls and timer runs share one thread, so they never overlap. */
class ServiceThreadTest {
    private val thread = ServiceThread()

    @AfterTest
    fun release() = thread.close()

    @Test
    fun `a call runs on the thread of the timer and gives its result`() {
        val timerThread = CompletableFuture<Thread>()
        thread.schedule(Duration.ZERO) { timerThread.complete(Thread.currentThread()) }

        val callThread = thread.call { Thread.currentThread() }

        assertEquals(timerThread.get(10, TimeUnit.SECONDS), callThread)
    }

    @Test
    fun `an exception of a call reaches the caller`() {
        val failure = assertFailsWith<IllegalStateException> { thread.call { error("kaputt") } }

        assertEquals("kaputt", failure.message)
    }

    /** PS5 test 12 (P1): a stop lets the running task run finish; later timer runs no longer start. */
    @Test
    fun `closing waits for the running task and drops the waiting ones`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val finished = AtomicBoolean(false)
        val later = AtomicBoolean(false)
        thread.schedule(Duration.ZERO) {
            started.countDown()
            release.await()
            finished.set(true)
        }
        thread.schedule(Duration.ofMillis(1)) { later.set(true) }
        assertTrue(started.await(10, TimeUnit.SECONDS))

        val closing = CompletableFuture.runAsync { thread.close() }
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!thread.stopping && System.nanoTime() < deadline) Thread.onSpinWait()
        release.countDown()
        closing.get(10, TimeUnit.SECONDS)

        assertTrue(finished.get())
        assertFalse(later.get())
    }
}
