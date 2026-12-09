package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PublishSchedule
import ink.stroh.stfuok.core.domain.PublishTime
import java.time.DayOfWeek.MONDAY
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class PublishScheduleTest {

    private val berlin = ZoneId.of("Europe/Berlin")

    /** ADD 2, DEC Q42a: now from the injected clock, local slot times in its zone, the result as an instant. */
    @Test
    fun theLocalPublishTimeBecomesAnInstantInTheZoneOfTheClock() {
        val clock = MutableClock(Instant.parse("2026-12-07T09:00:00Z"), berlin)
        val schedule = PublishSchedule(listOf(PublishTime(MONDAY, LocalTime.parse("18:00"), 0)), LocalDateTime.parse("2026-12-07T10:00"), null, clock)

        assertEquals(Instant.parse("2026-12-07T17:00:00Z"), schedule.next())
        assertEquals(LocalDateTime.parse("2026-12-14T18:00"), schedule.suggestion())
    }
}
