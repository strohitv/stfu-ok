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

    /** ChooseSingleStartTimeControl.cs: without a schedule only "nicht überwachen" and "privat"; the global row explains itself. */
    @Test
    fun withoutAScheduleOnlyTheTwoCheckboxesShow() {
        val path = StartTimesRow("/vlog", false, emptyList(), start, WatchPathId(2))
        val global = StartTimesRow("Für alle nicht eingestellten Pfade:", true, emptyList(), start, null, global = true)

        val shown = FxThread.run {
            val forPath = StartTimeSettings(bundle).also { it.show(path) }
            val forGlobal = StartTimeSettings(bundle).also { it.show(global) }
            listOf(
                listOf(forPath.useStartDate.isVisible, forPath.startDate.isVisible, forPath.useStartSlot.isVisible, forPath.explanation.isVisible),
                listOf(forGlobal.useStartDate.isVisible, forGlobal.startDate.isVisible, forGlobal.useStartSlot.isVisible, forGlobal.explanation.isVisible),
            )
        }

        assertEquals(listOf(listOf(false, false, false, false), listOf(true, true, false, true)), shown)
    }
}
