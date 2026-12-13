package ink.stroh.stfuok.adapter.system

import org.junit.jupiter.api.AfterEach
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
