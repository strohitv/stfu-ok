package ink.stroh.stfuok.playlistservice.app.engine

import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
}
