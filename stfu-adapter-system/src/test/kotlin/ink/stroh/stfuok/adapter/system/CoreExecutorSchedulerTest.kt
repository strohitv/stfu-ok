package ink.stroh.stfuok.adapter.system

import org.junit.jupiter.api.AfterEach
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** What the production scheduler adds to the contract (DEC L1, Q31h): the core executor, cancel, close. */
class CoreExecutorSchedulerTest {
    private val core = Executors.newSingleThreadExecutor { task -> Thread(task, "test-core") }
    private val scheduler = CoreExecutorScheduler(core)

    @AfterEach
    fun release() {
        scheduler.close()
        core.shutdownNow()
    }

    @Test
    fun tasksRunOnTheCoreExecutor() {
        val thread = CompletableFuture<String>()

        scheduler.schedule(Duration.ofMillis(10)) { thread.complete(Thread.currentThread().name) }

        assertEquals("test-core", thread.get(10, TimeUnit.SECONDS))
    }

    @Test
    fun aTaskCancelledWhileItWaitsForTheCoreExecutorDoesNotRun() {
        val queued = LinkedBlockingQueue<Runnable>()
        val held = CoreExecutorScheduler(Executor { queued.put(it) })
        var ran = false
        try {
            val task = held.schedule(Duration.ofMillis(10)) { ran = true }
            val handedOver = assertNotNull(queued.poll(10, TimeUnit.SECONDS))

            task.cancel()
            handedOver.run()

            assertEquals(false, ran)
        } finally {
            held.close()
        }
    }

    @Test
    fun afterCloseNothingRunsAndSchedulingIsIgnored() {
        val ran = AtomicInteger()
        scheduler.schedule(Duration.ofMillis(20)) { ran.incrementAndGet() }

        scheduler.close()
        scheduler.schedule(Duration.ZERO) { ran.incrementAndGet() }.cancel()

        core.submit { }.get(10, TimeUnit.SECONDS)
        assertEquals(0, ran.get())
    }
}
