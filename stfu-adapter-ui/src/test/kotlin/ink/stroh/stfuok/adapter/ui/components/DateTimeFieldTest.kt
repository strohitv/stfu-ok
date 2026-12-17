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
}
