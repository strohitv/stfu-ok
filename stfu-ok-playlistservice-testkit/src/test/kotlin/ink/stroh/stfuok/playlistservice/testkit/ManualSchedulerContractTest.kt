package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.port.outbound.SchedulerPort
import java.time.Duration

/** The test fake keeps the scheduler contract (PS5 test 10). */
class ManualSchedulerContractTest : SchedulerContract() {
    private val clock = MutableClock()
    private val start = clock.instant()
    private val manual = ManualScheduler(clock)

    override val scheduler: SchedulerPort = manual

    override fun elapse(duration: Duration) = manual.advance(duration)

    override fun elapsed(): Duration = Duration.between(start, clock.instant())
}
