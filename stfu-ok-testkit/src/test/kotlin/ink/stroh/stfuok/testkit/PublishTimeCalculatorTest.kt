package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.PublishTimeCalculator
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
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

    @Test
    fun exampleBStartExactlyAtASlot() {
        assertEquals(listOf("2026-12-07T18:00", "2026-12-09T18:00", "suggestion 2026-12-11T18:00"), schedule(monWedFri, "2026-12-07T18:00", videos = 2))
    }

    @Test
    fun exampleCStartAfterTheSlotOfTheDay() {
        assertEquals(listOf("2026-12-09T18:00", "2026-12-11T18:00", "suggestion 2026-12-14T18:00"), schedule(monWedFri, "2026-12-07T19:00", videos = 2))
    }

    @Test
    fun exampleDDailyWithASkipDayOnMonday() {
        val daily = DayOfWeek.entries.map { slot(it, "18:00", skipDays = if (it == MONDAY) 1 else 0) }

        assertEquals(
            listOf("2026-12-07T18:00", "2026-12-09T18:00", "2026-12-10T18:00", "suggestion 2026-12-11T18:00"),
            schedule(daily, "2026-12-07T10:00", videos = 3),
        )
    }

    @Test
    fun exampleEAStartAWeekAgoMovesForward() {
        assertEquals(listOf("2026-12-07T18:00", "2026-12-09T18:00", "suggestion 2026-12-11T18:00"), schedule(monWedFri, "2026-11-30T18:00", videos = 2))
    }

    @Test
    fun exampleGSkipSixDaysStaysWeekly() {
        assertEquals(
            listOf("2026-12-12T12:00", "2026-12-19T12:00", "2026-12-26T12:00", "suggestion 2027-01-02T12:00"),
            schedule(listOf(slot(SATURDAY, "12:00", skipDays = 6)), "2026-12-07T10:00", videos = 3),
        )
    }

    @Test
    fun exampleHUnsortedListKeepsListOrder() {
        assertEquals(
            listOf("2026-12-07T18:00", "2026-12-11T18:00", "2026-12-14T18:00", "suggestion 2026-12-18T18:00"),
            schedule(listOf(slot(FRIDAY, "18:00"), slot(MONDAY, "18:00")), "2026-12-07T10:00", videos = 3),
        )
    }

    @Test
    fun exampleITwoSlotsOnOneDay() {
        val at = LocalDateTime.parse("2026-12-07T08:00")

        assertEquals(
            listOf("2026-12-07T10:00", "2026-12-07T18:00", "2026-12-14T10:00", "2026-12-14T18:00", "suggestion 2026-12-21T10:00"),
            schedule(listOf(slot(MONDAY, "10:00"), slot(MONDAY, "18:00")), "2026-12-07T08:00", videos = 4, at = at),
        )
    }

    /** List order, not time order: a week of 10:00 slots, then a week of 18:00 slots. */
    @Test
    fun exampleMDailyTwiceKeepsListOrder() {
        val twiceDaily = DayOfWeek.entries.map { slot(it, "10:00") } + DayOfWeek.entries.map { slot(it, "18:00") }
        val at = LocalDateTime.parse("2026-12-07T08:00")

        assertEquals(
            listOf("2026-12-07T10:00", "2026-12-08T10:00", "2026-12-09T10:00", "2026-12-10T10:00", "suggestion 2026-12-11T10:00"),
            schedule(twiceDaily, "2026-12-07T08:00", videos = 4, at = at),
        )
    }

    /** SC8: the chosen start slot is used (the old UI never passed it). */
    @Test
    fun exampleFStartIndex() {
        assertEquals(
            listOf("2026-12-11T18:00", "2026-12-14T18:00", "suggestion 2026-12-16T18:00"),
            schedule(monWedFri, "2026-12-07T10:00", videos = 2, startIndex = 2),
        )
    }

    /** Skip 7 makes it every second week; no entry qualifies after the skip, so the next in list order is taken (Q42c). */
    @Test
    fun exampleKSkipSevenDaysIsEverySecondWeek() {
        assertEquals(
            listOf("2026-12-12T12:00", "2026-12-26T12:00", "2027-01-09T12:00", "suggestion 2027-01-23T12:00"),
            schedule(listOf(slot(SATURDAY, "12:00", skipDays = 7)), "2026-12-07T10:00", videos = 3),
        )
    }

    /** SC12: the old app looped forever here (R-S1); now the past start moves forward slot by slot. */
    @Test
    fun exampleJTwoSlotsOnOneDayFromAPastStartEnds() {
        val at = LocalDateTime.parse("2026-12-07T08:00")

        assertEquals(
            listOf("2026-12-07T10:00", "2026-12-07T18:00", "2026-12-14T10:00", "suggestion 2026-12-14T18:00"),
            schedule(listOf(slot(MONDAY, "10:00"), slot(MONDAY, "18:00")), "2026-11-30T08:00", videos = 3, at = at),
        )
    }

    /** Fixes R-S4: a preview never changes the next result (the old one cleared the same-day rule). */
    @Test
    fun aPreviewDoesNotChangeTheNextResult() {
        val calculator = PublishTimeCalculator(monWedFri, LocalDateTime.parse("2026-12-07T18:00"))

        val preview = calculator.preview(now)

        assertEquals(listOf("2026-12-07T18:00", "2026-12-07T18:00"), listOf(preview, calculator.next(now)).map { it.toString() })
    }

    /** ADD 2: day and week boundaries, Sunday 23:59 then Monday 00:00. */
    @Test
    fun slotsAroundMidnightCrossTheWeekBoundary() {
        val at = LocalDateTime.parse("2026-12-13T23:00")

        assertEquals(
            listOf("2026-12-13T23:59", "2026-12-14T00:00", "2026-12-20T23:59", "suggestion 2026-12-21T00:00"),
            schedule(listOf(slot(SUNDAY, "23:59"), slot(MONDAY, "00:00")), "2026-12-13T23:00", videos = 3, at = at),
        )
    }

    /** The publish times of [videos] videos, then the preview saved as the next upload suggestion. */
    private fun schedule(times: List<PublishTime>, start: String, videos: Int, startIndex: Int? = null, at: LocalDateTime = now): List<String> {
        val calculator = PublishTimeCalculator(times, LocalDateTime.parse(start), startIndex)
        return List(videos) { calculator.next(at).toString() } + "suggestion ${calculator.preview(at)}"
    }

    private fun slot(day: DayOfWeek, time: String, skipDays: Int = 0) = PublishTime(day, LocalTime.parse(time), skipDays)
}
