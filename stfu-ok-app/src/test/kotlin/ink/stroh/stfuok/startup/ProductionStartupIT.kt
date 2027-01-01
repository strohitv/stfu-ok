package ink.stroh.stfuok.startup

import ink.stroh.stfuok.adapter.system.CoreExecutorScheduler
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The app starts with its production adapters only, without the test fakes (DEC K2, L4); the test configuration still
 * keeps the database under target/ and the main window closed.
 */
@SpringBootTest
class ProductionStartupIT {
    @Autowired
    lateinit var scheduler: SchedulerPort

    @Autowired
    lateinit var pathRules: PathRules

    @Test
    fun theProductionSchedulerAndThePathRulesOfThisSystemAreUsed() {
        assertIs<CoreExecutorScheduler>(scheduler)
        assertEquals(PathRules.forOsName(System.getProperty("os.name")), pathRules)
    }

    @Test
    fun aScheduledTaskRunsOnTheCoreThread() {
        val thread = CompletableFuture<String>()

        scheduler.schedule(Duration.ZERO) { thread.complete(Thread.currentThread().name) }

        assertEquals("stfu-ok-core", thread.get(10, TimeUnit.SECONDS))
    }
}
