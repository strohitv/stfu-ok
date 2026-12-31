package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.domain.WatchPathId
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.Executor

/**
 * The dialog "Veröffentlichungsstartzeiten wählen" (old W9 with one C5 per path, DEC Q185-Q188): the active paths of
 * every account and the global row. Port calls run on [core] (DEC Q31h), the properties change on [fx] only.
 */
class StartTimesModel(
    private val runs: RunControlPort,
    private val accounts: AccountPort,
    private val messages: UiMessages,
    private val clock: Clock,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** One row per active path, in the order of the core. */
    val rows: ObservableList<StartTimesRow> = FXCollections.observableArrayList()

    /** "Für alle nicht eingestellten Pfade" (DEC Q186): replaced by each [open]. */
    var global: StartTimesRow = globalRow(showsSchedule = false)
        private set

    /** Shows the dialog, once the read worked; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    /** Shows a German error text instead of the dialog; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    fun open() = core.execute {
        val read = when (val result = runs.startTimes(caller)) {
            is UseCaseResult.Failure -> return@execute fx.execute { onError(messages.text(result.error.message)) }
            is UseCaseResult.Success -> result.value
        }
        val titles = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts.orEmpty().associate { it.account.id to it.account.title }
        val severalAccounts = read.map { it.accountId }.distinct().size > 1
        fx.execute {
            rows.setAll(
                read.map {
                    StartTimesRow(
                        watchPathId = it.watchPathId,
                        title = if (severalAccounts) "${it.directory} (${titles[it.accountId] ?: it.accountId.value})" else it.directory,
                        showsSchedule = it.schedules,
                        slotChoices = it.publishTimes.mapIndexed { index, time -> slotText(index, time) },
                        prefilledStart = it.prefilledStart,
                    )
                },
            )
            global = globalRow(showsSchedule = read.any { it.schedules })
            onOpen()
        }
    }

    /**
     * What the user chose (ChooseStartTimesForm.cs): ignored paths, and the options of each path that was set (ignored,
     * private or with its own start date); the others get the global row's values: ignored with it (DEC Q186), else
     * its options as defaults.
     */
    fun choices(): StartChoices {
        val (set, notSet) = rows.partition { it.ignore.get() || it.uploadPrivate.get() || it.useStartDate.get() }
        val ignored = set.filter { it.ignore.get() } + if (global.ignore.get()) notSet else emptyList()
        val options = set.filter { !it.ignore.get() }.associate { it.watchPathId!! to it.options() }
        return StartChoices(ignored.mapNotNull { it.watchPathId }.toSet(), options, global.options())
    }

    /** ChooseSingleStartTimeControl.cs without a path: its start date is ticked and prefilled with the next full hour. */
    private fun globalRow(showsSchedule: Boolean) = StartTimesRow(
        title = messages.text("startTimes.global"),
        showsSchedule = showsSchedule,
        slotChoices = emptyList(),
        prefilledStart = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).plusHours(1),
        watchPathId = null,
        global = true,
    )

    /** The old combo text "0: Montag 18:00 +0" (German weekday, DEC Q188). */
    private fun slotText(index: Int, time: PublishTime) =
        messages.text("startTimes.slot", "$index", messages.text("templates.weekday.${time.dayOfWeek.name}"), time.time.format(TIME), "${time.skipDays}")

    private companion object {
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

/**
 * One C5 block of the dialog: [showsSchedule] shows the start date (the path's template schedules, or for the
 * [global] row any path's); a path that schedules and the global row start with the start date ticked
 * (ChooseSingleStartTimeControl.cs). Only a path offers a start slot.
 */
class StartTimesRow(
    val title: String,
    val showsSchedule: Boolean,
    val slotChoices: List<String>,
    prefilledStart: LocalDateTime,
    /** null for the global row */
    val watchPathId: WatchPathId?,
    val global: Boolean = false,
) {
    val showsSlot: Boolean = showsSchedule && !global

    /** "Pfad dieses mal nicht überwachen" */
    val ignore: BooleanProperty = SimpleBooleanProperty(false)

    /** "Videos privat hochladen" */
    val uploadPrivate: BooleanProperty = SimpleBooleanProperty(false)

    /** "Eigener Startzeitpunkt" and its date */
    val useStartDate: BooleanProperty = SimpleBooleanProperty(showsSchedule || global)
    val startDate: ObjectProperty<LocalDateTime?> = SimpleObjectProperty(prefilledStart)

    /** "Eigener Starttag" and the chosen slot */
    val useStartSlot: BooleanProperty = SimpleBooleanProperty(false)
    val startSlot: IntegerProperty = SimpleIntegerProperty(if (slotChoices.isEmpty()) -1 else 0)

    /** The old ReenableControls. */
    val privateEnabled: BooleanProperty = SimpleBooleanProperty(true)
    val useStartDateEnabled: BooleanProperty = SimpleBooleanProperty(true)
    val startDateEnabled: BooleanProperty = SimpleBooleanProperty(useStartDate.get())
    val startSlotEnabled: BooleanProperty = SimpleBooleanProperty(false)

    init {
        ignore.addListener { _, _, on -> if (on) listOf(uploadPrivate, useStartDate, useStartSlot).forEach { it.set(false) }; reenable() }
        uploadPrivate.addListener { _, _, on ->
            if (on) listOf(useStartDate, useStartSlot).forEach { it.set(false) } else if (global) useStartDate.set(true)
            reenable()
        }
        useStartDate.addListener { _, _, on ->
            if (!on) useStartSlot.set(false)
            if (!on && global) uploadPrivate.set(true)
            reenable()
        }
        useStartSlot.addListener { _ -> reenable() }
    }

    /** The start date only while ticked, the slot only while ticked. */
    fun options() = StartOptions(
        uploadPrivate = uploadPrivate.get(),
        startDate = startDate.get().takeIf { useStartDate.get() },
        startIndex = startSlot.get().takeIf { useStartSlot.get() },
    )

    private fun reenable() {
        privateEnabled.set(!ignore.get())
        useStartDateEnabled.set(!ignore.get() && !uploadPrivate.get())
        startDateEnabled.set(useStartDate.get())
        startSlotEnabled.set(useStartSlot.get())
    }
}

/** The dialog's result, handed to RunControlPort.startAutoUploader by the start control (DEC Q185, F9). */
data class StartChoices(val ignoredThisTime: Set<WatchPathId>, val startOptions: Map<WatchPathId, StartOptions>, val defaultStartOptions: StartOptions)
