package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PublishSchedule
import ink.stroh.stfuok.core.domain.PublishTime
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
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

    /** DEC Q42b: on 29.03.2026 02:30 does not exist in Berlin; it moves later by the gap, to 03:30 summer time. */
    @Test
    fun aSlotInTheSpringGapMovesLaterByTheGap() {
        val clock = MutableClock(Instant.parse("2026-03-28T09:00:00Z"), berlin)
        val schedule = PublishSchedule(listOf(PublishTime(SUNDAY, LocalTime.parse("02:30"), 0)), LocalDateTime.parse("2026-03-28T10:00"), null, clock)

        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), schedule.next())
    }

    /** DEC Q42b: on 25.10.2026 02:30 happens twice in Berlin; the earlier offset (summer time) is taken. */
    @Test
    fun aSlotInTheAutumnOverlapTakesTheEarlierOffset() {
        val clock = MutableClock(Instant.parse("2026-10-24T09:00:00Z"), berlin)
        val schedule = PublishSchedule(listOf(PublishTime(SUNDAY, LocalTime.parse("02:30"), 0)), LocalDateTime.parse("2026-10-24T10:00"), null, clock)

        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), schedule.next())
    }
}
