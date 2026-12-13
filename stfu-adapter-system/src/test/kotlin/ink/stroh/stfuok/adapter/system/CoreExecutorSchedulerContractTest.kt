package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.testkit.SchedulerContract
import org.junit.jupiter.api.AfterEach
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertTrue

/** The production scheduler keeps the scheduler contract on real time with short delays (DEC L1, L2). */
class CoreExecutorSchedulerContractTest : SchedulerContract() {
    private val core = Executors.newSingleThreadExecutor()
    private val adapter = CoreExecutorScheduler(core)
    private val start = System.nanoTime()

    override val scheduler: SchedulerPort = adapter

    /** A last task due after [duration] marks that every earlier one has run (contract: order by due time). */
    override fun elapse(duration: Duration) {
        val done = CountDownLatch(1)
        adapter.schedule(duration) { done.countDown() }
        assertTrue(done.await(10, TimeUnit.SECONDS))
    }

    override fun elapsed(): Duration = Duration.ofNanos(System.nanoTime() - start)

    @AfterEach
    fun release() {
        adapter.close()
        core.shutdownNow()
    }
}
