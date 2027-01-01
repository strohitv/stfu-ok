package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import java.time.Duration

/** The test fake keeps the scheduler contract (DEC L2). */
class ManualSchedulerContractTest : SchedulerContract() {
    private val clock = MutableClock()
    private val start = clock.instant()
    private val manual = ManualScheduler(clock)

    override val scheduler: SchedulerPort = manual

    override fun elapse(duration: Duration) = manual.advance(duration)

    override fun elapsed(): Duration = Duration.between(start, clock.instant())
}
