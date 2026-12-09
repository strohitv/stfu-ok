package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.PublishTimeCalculator
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Characterization tests from the worked examples of analysis/06 2.3 (NOW Mo 2026-12-07 10:00 unless noted). */
class PublishTimeCalculatorTest {

    private val now = LocalDateTime.parse("2026-12-07T10:00")
    private val monWedFri = listOf(slot(MONDAY, "18:00"), slot(WEDNESDAY, "18:00"), slot(FRIDAY, "18:00"))

    @Test
    fun exampleAMondayWednesdayFriday() {
        assertEquals(
            listOf("2026-12-07T18:00", "2026-12-09T18:00", "2026-12-11T18:00", "2026-12-14T18:00", "suggestion 2026-12-16T18:00"),
            schedule(monWedFri, "2026-12-07T10:00", videos = 4),
        )
    }

    /** The publish times of [videos] videos, then the preview saved as the next upload suggestion. */
    private fun schedule(times: List<PublishTime>, start: String, videos: Int, startIndex: Int? = null, at: LocalDateTime = now): List<String> {
        val calculator = PublishTimeCalculator(times, LocalDateTime.parse(start), startIndex)
        return List(videos) { calculator.next(at).toString() } + "suggestion ${calculator.preview(at)}"
    }

    private fun slot(day: DayOfWeek, time: String, skipDays: Int = 0) = PublishTime(day, LocalTime.parse(time), skipDays)
}
