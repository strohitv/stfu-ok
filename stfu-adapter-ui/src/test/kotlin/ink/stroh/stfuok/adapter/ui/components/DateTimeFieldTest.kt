package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** The date-time input of the scheduling views (DEC Q184): a date picker plus hour and minute spinners. */
class DateTimeFieldTest {
    @Test
    fun aValueIsShownAndEditingAnyPartChangesIt() {
        val seen = FxThread.run {
            val field = DateTimeField()
            field.value = LocalDateTime.parse("2026-12-20T18:30")
            val shown = listOf(field.date.value, field.hour.value, field.minute.value)
            field.date.value = LocalDate.parse("2026-12-24")
            val afterDate = field.value
            field.hour.valueFactory.value = 7
            val afterHour = field.value
            field.minute.valueFactory.value = 5
            listOf(shown, afterDate, afterHour, field.value)
        }

        assertEquals(
            listOf(
                listOf(LocalDate.parse("2026-12-20"), 18, 30),
                LocalDateTime.parse("2026-12-24T18:30"),
                LocalDateTime.parse("2026-12-24T07:30"),
                LocalDateTime.parse("2026-12-24T07:05"),
            ),
            seen,
        )
    }

    /** Hours 0..23 and minutes 0..59 without wrapping; null empties the date, and a date picked then keeps the time. */
    @Test
    fun theSpinnersStayInTheirRangeAndNullClearsTheDate() {
        val seen = FxThread.run {
            val field = DateTimeField()
            field.value = LocalDateTime.parse("2026-12-20T23:59")
            field.hour.increment()
            field.minute.increment()
            val atTheTop = field.value
            field.value = LocalDateTime.parse("2026-12-20T00:00")
            field.hour.decrement()
            field.minute.decrement()
            val atTheBottom = field.value
            field.value = LocalDateTime.parse("2026-12-20T18:30")
            field.value = null
            val cleared = listOf(field.date.value, field.value)
            field.date.value = LocalDate.parse("2026-12-24")
            listOf(atTheTop, atTheBottom, cleared, field.value)
        }

        assertEquals(
            listOf(
                LocalDateTime.parse("2026-12-20T23:59"),
                LocalDateTime.parse("2026-12-20T00:00"),
                listOf(null, null),
                LocalDateTime.parse("2026-12-24T18:30"),
            ),
            seen,
        )
    }
}
