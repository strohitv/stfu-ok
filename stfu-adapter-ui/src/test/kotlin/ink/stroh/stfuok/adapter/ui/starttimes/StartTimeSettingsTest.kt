package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.WatchPathId
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** One block of the start-times dialog (old C5): it shows a [StartTimesRow] and writes the choices back. */
class StartTimeSettingsTest {
    private val bundle = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle
    private val start = LocalDateTime.parse("2026-12-21T18:00")

    @Test
    fun aSchedulingPathShowsEverythingAndWritesBack() {
        val row = StartTimesRow("/lp", true, listOf("0: Montag 18:00 +0", "1: Freitag 16:30 +2"), start, WatchPathId(1))

        val shown = FxThread.run {
            val c = StartTimeSettings(bundle).also { it.show(row) }
            val before = listOf(
                c.title.text, c.startDate.value, c.startSlot.items.toList(), c.startSlot.isDisable, c.explanation.isVisible,
                listOf(c.useStartDate, c.startDate, c.useStartSlot, c.startSlot).all { it.isVisible },
            )
            c.useStartSlot.isSelected = true
            c.startSlot.selectionModel.select(1)
            c.startDate.value = LocalDateTime.parse("2027-01-04T18:00")
            c.uploadPrivate.isSelected = true
            before + listOf(row.startSlot.get(), row.startDate.get(), row.useStartDate.get(), c.useStartDate.isDisable)
        }

        assertEquals(
            listOf(
                "/lp", start, listOf("0: Montag 18:00 +0", "1: Freitag 16:30 +2"), true, false, true,
                1, LocalDateTime.parse("2027-01-04T18:00"), false, true,
            ),
            shown,
        )
    }
}
