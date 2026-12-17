package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.paths.FakeRunControlPort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.DirectoryStartTimes
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The start-times dialog (old W9 and C5, DEC Q185-Q188): one row per active path of every account and the global row.
 * Port calls run on the core executor, property changes on the JavaFX one; both run at once here and mark where.
 */
class StartTimesModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val runs = FakeRunControlPort { where == "core" }
    private val accounts = FakeAccountPort { where == "core" }
    private val clock = Clock.fixed(Instant.parse("2026-12-17T09:20:00Z"), ZoneId.of("Europe/Berlin"))
    private val model = StartTimesModel(runs, accounts, messages, clock, marking("core"), marking("fx"))
    private val channelA = AccountId("UC1")
    private val channelB = AccountId("UC2")
    private val opened = mutableListOf<String>()
    private val monday = PublishTime(DayOfWeek.MONDAY, LocalTime.parse("18:00"), 0)
    private val friday = PublishTime(DayOfWeek.FRIDAY, LocalTime.parse("16:30"), 2)
    private val start = LocalDateTime.parse("2026-12-21T18:00")

    init {
        model.onOpen = { opened += where }
        accounts.overview = AccountOverview(
            listOf(
                AccountState(Account(channelA, channelId = "UC1", title = "Strohi"), authorized = true),
                AccountState(Account(channelB, channelId = "UC2", title = "Zweitkanal"), authorized = false),
            ),
            null,
        )
    }

    private fun rows(vararg rows: DirectoryStartTimes) {
        runs.startTimeRows = UseCaseResult.Success(rows.toList())
    }

    /** DEC Q187: a row per active path; the channel title is added only when several accounts have rows. */
    @Test
    fun openingMakesARowPerPathNamedByDirectoryAndChannel() {
        rows(
            DirectoryStartTimes(WatchPathId(1), "/lp", true, listOf(monday), start, channelA),
            DirectoryStartTimes(WatchPathId(2), "/vlog", false, emptyList(), start, channelB),
        )

        model.open()
        val both = model.rows.map { it.title }
        rows(DirectoryStartTimes(WatchPathId(1), "/lp", true, listOf(monday), start, channelA))
        model.open()

        assertEquals(listOf("/lp (Strohi)", "/vlog (Zweitkanal)"), both)
        assertEquals(listOf("/lp"), model.rows.map { it.title })
        assertEquals(listOf("fx", "fx"), opened)
    }

    /**
     * ChooseSingleStartTimeControl.cs: a path whose template schedules starts with its own start date ticked and
     * prefilled, its slots listed as "0: Montag 18:00 +0", the first chosen; one that does not schedules has neither.
     */
    @Test
    fun aSchedulingPathOffersItsStartDateAndSlots() {
        rows(
            DirectoryStartTimes(WatchPathId(1), "/lp", true, listOf(monday, friday), start, channelA),
            DirectoryStartTimes(WatchPathId(2), "/vlog", false, emptyList(), start, channelA),
        )

        model.open()

        val (lp, vlog) = model.rows
        assertEquals(
            listOf(true, true, start, listOf("0: Montag 18:00 +0", "1: Freitag 16:30 +2"), 0, false),
            listOf(lp.showsSchedule, lp.useStartDate.get(), lp.startDate.get(), lp.slotChoices, lp.startSlot.get(), lp.useStartSlot.get()),
        )
        assertEquals(listOf(false, false, emptyList<String>()), listOf(vlog.showsSchedule, vlog.useStartDate.get(), vlog.slotChoices))
        assertEquals(listOf(false, false), listOf(lp.ignore.get(), lp.uploadPrivate.get()))
    }

    private fun StartTimesRow.state() = listOf(ignore, uploadPrivate, useStartDate, useStartSlot).joinToString("") { if (it.get()) "x" else "-" } +
        " " + listOf(privateEnabled, useStartDateEnabled, startDateEnabled, startSlotEnabled).joinToString("") { if (it.get()) "e" else "d" }

    /** ChooseSingleStartTimeControl.cs: "nicht überwachen" clears and locks the rest, "privat" clears the start date and slot. */
    @Test
    fun theCheckboxesOfAPathFollowTheOldRules() {
        rows(DirectoryStartTimes(WatchPathId(1), "/lp", true, listOf(monday), start, channelA))
        model.open()
        val row = model.rows.single()
        val states = mutableListOf(row.state())

        row.useStartSlot.set(true)
        states += row.state()
        row.uploadPrivate.set(true)
        states += row.state()
        row.uploadPrivate.set(false)
        states += row.state()
        row.useStartDate.set(true)
        row.useStartSlot.set(true)
        row.ignore.set(true)
        states += row.state()
        row.ignore.set(false)
        states += row.state()
        row.useStartDate.set(true)
        row.useStartSlot.set(true)
        row.useStartDate.set(false)
        states += row.state()

        assertEquals(listOf("--x- eeed", "--xx eeee", "-x-- eddd", "---- eedd", "x--- dddd", "---- eedd", "---- eedd"), states)
    }

    /**
     * ChooseStartTimesForm.cs: the global row shows a start date (ticked, the next full hour) only when a path schedules,
     * never a slot; unticking its start date ticks "privat", unticking "privat" ticks the start date again.
     */
    @Test
    fun theGlobalRowHasItsOwnStartAndRules() {
        rows(DirectoryStartTimes(WatchPathId(2), "/vlog", false, emptyList(), start, channelA))
        model.open()
        val withoutSchedule = model.global.showsSchedule
        rows(
            DirectoryStartTimes(WatchPathId(1), "/lp", true, listOf(monday), start, channelA),
            DirectoryStartTimes(WatchPathId(2), "/vlog", false, emptyList(), start, channelA),
        )
        model.open()
        val global = model.global
        val first = listOf(global.title, global.showsSchedule, global.showsSlot, global.startDate.get(), global.state())

        global.useStartDate.set(false)
        val unticked = global.state()
        global.uploadPrivate.set(false)

        assertEquals(false, withoutSchedule)
        assertEquals(listOf("Für alle nicht eingestellten Pfade:", true, false, LocalDateTime.parse("2026-12-17T11:00"), "--x- eeed"), first)
        assertEquals("-x-- eddd", unticked)
        assertEquals("--x- eeed", global.state())
        assertEquals(true, model.rows.single { it.title == "/lp" }.showsSlot)
    }

    private fun fourPaths() {
        rows(*(1..4).map { DirectoryStartTimes(WatchPathId(it.toLong()), "/p$it", true, listOf(monday, friday), start, channelA) }.toTypedArray())
        model.open()
    }

    /** Ignored paths, private paths and paths with their own start date and slot; a path left "not set" uses the defaults. */
    @Test
    fun theChoicesNameEachPathThatWasSet() {
        fourPaths()
        val (ignored, private, own, notSet) = model.rows
        ignored.ignore.set(true)
        private.uploadPrivate.set(true)
        own.startDate.set(LocalDateTime.parse("2027-01-04T18:00"))
        own.useStartSlot.set(true)
        own.startSlot.set(1)
        notSet.useStartDate.set(false)

        val choices = model.choices()

        assertEquals(setOf(WatchPathId(1)), choices.ignoredThisTime)
        assertEquals(
            mapOf(
                WatchPathId(2) to StartOptions(uploadPrivate = true),
                WatchPathId(3) to StartOptions(startDate = LocalDateTime.parse("2027-01-04T18:00"), startIndex = 1),
            ),
            choices.startOptions,
        )
        assertEquals(StartOptions(startDate = LocalDateTime.parse("2026-12-17T11:00")), choices.defaultStartOptions)
    }

    /** DEC Q186: a global "nicht überwachen" ignores every path left "not set"; a global "privat" becomes the default. */
    @Test
    fun theGlobalRowDecidesForThePathsLeftNotSet() {
        fourPaths()
        model.rows.drop(1).forEach { it.useStartDate.set(false) }
        model.rows[1].uploadPrivate.set(true)
        model.global.ignore.set(true)
        val ignoring = model.choices()
        model.global.ignore.set(false)
        model.global.uploadPrivate.set(true)

        val privately = model.choices()

        assertEquals(setOf(WatchPathId(3), WatchPathId(4)), ignoring.ignoredThisTime)
        assertEquals(setOf(WatchPathId(1), WatchPathId(2)), ignoring.startOptions.keys)
        assertEquals(emptySet(), privately.ignoredThisTime)
        assertEquals(StartOptions(uploadPrivate = true), privately.defaultStartOptions)
        assertEquals(StartOptions(startDate = start), privately.startOptions[WatchPathId(1)])
    }

    /** A failed read shows the German error instead of the dialog. */
    @Test
    fun aFailedReadShowsTheErrorInsteadOfTheDialog() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        val refusal = UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("READ"))
        runs.startTimeRows = UseCaseResult.Failure(refusal)

        model.open()

        assertEquals(listOf("fx ${messages.text(refusal.message)}"), errors)
        assertEquals(emptyList(), opened)
    }
}
