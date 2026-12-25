package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executor

/** Which buttons of the tab "Aufgaben" are enabled. */
data class TaskActions(val new: Boolean, val edit: Boolean, val delete: Boolean, val retry: Boolean, val deleteAll: Boolean)

/**
 * PS7a P6, P7 (DEC Q285-Q287): the tab "Aufgaben": filters, the table and its actions. Client calls run on [worker],
 * the lists change on [fx] only; times are shown and filtered in [zone].
 */
class TasksModel(
    private val client: PlaylistServiceClient,
    private val texts: WindowTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val connection: ConnectionModel,
    private val zone: ZoneId,
    private val ticker: Ticker,
) {
    val rows: ObservableList<TaskRow> = FXCollections.observableArrayList()

    /** A channel id, or null for "Alle". */
    val channelFilter: ObjectProperty<Long?> = SimpleObjectProperty(null)

    /** OPEN, DONE or FAILED, or null for "Alle". */
    val stateFilter: ObjectProperty<String?> = SimpleObjectProperty(null)
    val textFilter: StringProperty = SimpleStringProperty("")
    val fromFilter: ObjectProperty<LocalDate?> = SimpleObjectProperty(null)
    val toFilter: ObjectProperty<LocalDate?> = SimpleObjectProperty(null)

    /** Shows a text in a message box; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Asks a yes/no question; on the JavaFX thread. */
    var confirm: (String) -> Boolean = { false }

    private val errors = ErrorTexts(texts)
    private var refresh: AutoCloseable? = null

    /** The window is shown: the tasks now and every [REFRESH] (P6), so the timer's results appear. */
    fun shown() {
        load()
        if (refresh == null) refresh = ticker.every(REFRESH) { fx.execute { load() } }
    }

    /** The window is hidden: no more refreshes until it is shown again. */
    fun hidden() {
        refresh?.close()
        refresh = null
    }

    fun close() = hidden()

    /** The filters as the API's query: whole days in [zone], both included. */
    fun query() = TaskQuery(
        channel = channelFilter.get(),
        states = listOfNotNull(stateFilter.get()),
        text = textFilter.get()?.trim()?.ifEmpty { null },
        from = fromFilter.get()?.atStartOfDay(zone)?.toInstant(),
        to = toFilter.get()?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.minusMillis(1),
    )

    /** Reads the tasks with the current filters. */
    fun load() {
        val filter = query()
        worker.execute {
            val result = client.tasks(filter)
            fx.execute {
                when (result) {
                    is ClientResult.Success -> rows.setAll(result.value.map { TaskRow.of(it, texts, zone) })
                    is ClientResult.Failure -> failed(result.error)
                }
            }
        }
    }

    /** The buttons for [selected]: every action needs the connection, the ones for one task a selection (P7). */
    fun actions(selected: TaskRow?): TaskActions {
        val connected = connection.connected.get()
        return TaskActions(
            new = connected,
            edit = connected && selected != null,
            delete = connected && selected != null,
            retry = connected && selected != null && canRetry(selected),
            deleteAll = connected && canDeleteAll(),
        )
    }

    /** "Erneut versuchen" is for failed tasks (DEC Q286). */
    fun canRetry(row: TaskRow) = row.task.state == "FAILED"

    /** "Erneut versuchen" with the shown version; the answer replaces the row. */
    fun retry(row: TaskRow) = worker.execute {
        val result = client.retryTask(row.task.id, row.task.version)
        fx.execute {
            when (result) {
                is ClientResult.Success -> replace(TaskRow.of(result.value, texts, zone))
                is ClientResult.Failure -> failedAndReload(result.error)
            }
        }
    }

    /** "Löschen" after the question, with the shown version. */
    fun delete(row: TaskRow) {
        if (!confirm(texts.text("tasks.delete.question"))) return
        worker.execute {
            val result = client.deleteTask(row.task.id, row.task.version)
            fx.execute {
                when (result) {
                    is ClientResult.Success -> load()
                    is ClientResult.Failure -> failedAndReload(result.error)
                }
            }
        }
    }

    /** "Alle löschen" needs one channel in the filter (DEC Q285). */
    fun canDeleteAll() = channelFilter.get() != null

    /** "Alle löschen": every task of the filter's channel, after the question naming [channelTitle]. */
    fun deleteAll(channelTitle: String) {
        val channel = channelFilter.get() ?: return
        if (!confirm(texts.text("tasks.deleteAll.question", channelTitle))) return
        worker.execute {
            val result = client.deleteAllTasks(channel)
            fx.execute {
                when (result) {
                    is ClientResult.Success -> load()
                    is ClientResult.Failure -> failedAndReload(result.error)
                }
            }
        }
    }

    private fun replace(row: TaskRow) {
        val index = rows.indexOfFirst { it.task.id == row.task.id }
        if (index >= 0) rows[index] = row else load()
    }

    /** A conflict or a gone task: the text, then the list as the service has it now. */
    private fun failedAndReload(error: ClientError) {
        failed(error)
        load()
    }

    private fun failed(error: ClientError) {
        connection.report(error)
        onError(errors.text(error))
    }

    private companion object {
        val REFRESH: Duration = Duration.ofSeconds(60)
    }
}
