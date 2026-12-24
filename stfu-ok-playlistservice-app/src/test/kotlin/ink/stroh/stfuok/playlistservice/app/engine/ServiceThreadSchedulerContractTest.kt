package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.playlistservice.testkit.SchedulerContract
import org.junit.jupiter.api.AfterEach
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.assertTrue

/** PS5 test 10: the service thread keeps the scheduler contract on real time with short delays. */
class ServiceThreadSchedulerContractTest : SchedulerContract() {
    private val thread = ServiceThread()
    private val start = System.nanoTime()

    override val scheduler: SchedulerPort = thread

    /** A last task due after [duration] marks that every earlier one has run (contract: order by due time). */
    override fun elapse(duration: Duration) {
        val done = CountDownLatch(1)
        thread.schedule(duration) { done.countDown() }
        assertTrue(done.await(10, TimeUnit.SECONDS))
    }

    override fun elapsed(): Duration = Duration.ofNanos(System.nanoTime() - start)

    @AfterEach
    fun release() = thread.close()
}
