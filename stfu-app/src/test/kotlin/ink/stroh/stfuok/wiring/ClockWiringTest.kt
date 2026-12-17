package ink.stroh.stfuok.wiring

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q42a: publish times are local times in the zone of the injected clock, which the app sets to the system zone. */
class ClockWiringTest {
    @Test
    fun theClockRunsInTheSystemZone() {
        assertEquals(ZoneId.systemDefault(), UseCaseConfiguration().clock().zone)
    }
}
