package ink.stroh.stfuok.adapter.system

import org.junit.jupiter.api.AfterEach
import ink.stroh.stfuok.testkit.RecordingLogger
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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

    /** At the end of the app the core executor may stop first; the hand-over is then dropped, logged only once. */
    @Test
    fun aRejectedHandOverIsLoggedOnce() {
        val attempts = CountDownLatch(3)
        val log = RecordingLogger()
        val stopped = CoreExecutorScheduler(Executor { attempts.countDown(); throw RejectedExecutionException("stopped") }, log)
        try {
            repeat(3) { stopped.schedule(Duration.ZERO) { } }

            assertTrue(attempts.await(10, TimeUnit.SECONDS))
            // The third attempt began after the first two were logged (one timer thread), so both are visible here.
            assertEquals(1, log.entries.size)
            assertTrue(log.entries.single().startsWith("WARNING"))
        } finally {
            stopped.close()
        }
    }

    @Test
    fun theTimerThreadIsNamedAndDoesNotKeepTheAppAlive() {
        val timerThread = CompletableFuture<Thread>()
        val probe = CoreExecutorScheduler(Executor { timerThread.complete(Thread.currentThread()) })
        try {
            probe.schedule(Duration.ZERO) { }

            val thread = timerThread.get(10, TimeUnit.SECONDS)
            assertEquals("stfu-ok-scheduler", thread.name)
            assertTrue(thread.isDaemon)
        } finally {
            probe.close()
        }
    }
}
