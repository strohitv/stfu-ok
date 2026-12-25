package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS7a items 20-25, P6, P7: the tab "Aufgaben". */
class TasksModelTest {
    private val fake = FakePlaylistServiceClient()

    /** The fake, recording the filters asked for. */
    private val client = object : PlaylistServiceClient by fake {
        val queries = mutableListOf<TaskQuery>()

        override fun tasks(filter: TaskQuery): ClientResult<List<TaskJson>> = fake.tasks(filter).also { queries += filter }
    }
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val zone = ZoneId.of("Europe/Berlin")
    private val connection = ConnectionModel(fake, "pi.local", texts, worker, fx)
    private val ticker = ManualTicker()
    private val model = TasksModel(client, texts, worker, fx, connection, zone, ticker)
    private val errors = mutableListOf<String>()
    private val planned: Instant = Instant.parse("2099-01-01T10:00:00Z")

    init {
        model.onError = { errors += it }
        connection.connected.set(true)
    }

    private fun channel(): Long {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))
        return (fake.link(LinkJson("c", "v", "http://127.0.0.1:1")) as ClientResult.Success).value.id
    }

    private fun task(channel: Long): TaskJson =
        (fake.createTask(TaskCreateJson(channel, "dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", planned)) as ClientResult.Success).value

    @Test
    fun eachFilterBecomesTheTaskQueryAndAlleSetsNothing() {
        val channel = channel()
        task(channel)

        model.textFilter.set("  ")
        model.load()
        settle(worker, fx)
        assertEquals(1, model.rows.size)
        model.channelFilter.set(channel)
        model.stateFilter.set("FAILED")
        model.textFilter.set("Folge")
        model.fromFilter.set(LocalDate.of(2026, 12, 24))
        model.toFilter.set(LocalDate.of(2026, 12, 31))
        model.load()
        settle(worker, fx)

        assertEquals(TaskQuery(), client.queries.first())
        assertEquals(
            TaskQuery(
                channel = channel,
                states = listOf("FAILED"),
                text = "Folge",
                from = Instant.parse("2026-12-23T23:00:00Z"),
                to = Instant.parse("2026-12-31T22:59:59.999Z"),
            ),
            client.queries.last(),
        )
        assertEquals(emptyList(), model.rows)
    }

    @Test
    fun whileShownTheTasksAreReadEvery60SecondsWithTheCurrentFilter() {
        model.shown()
        settle(worker, fx)
        assertEquals(listOf(Duration.ofSeconds(60)), ticker.running)
        val before = client.queries.size

        model.stateFilter.set("OPEN")
        ticker.tick()
        settle(worker, fx)
        assertEquals(before + 1, client.queries.size)
        assertEquals(listOf("OPEN"), client.queries.last().states)

        model.hidden()
        assertEquals(emptyList(), ticker.running)
        model.shown()
        model.close()
        assertEquals(emptyList(), ticker.running)
    }

    private fun loaded(): TaskRow {
        task(channel())
        model.load()
        settle(worker, fx)
        return model.rows.single()
    }

    @Test
    fun retryIsForFailedTasksAndReplacesTheRowWithTheNewVersion() {
        val row = loaded()
        assertFalse(model.canRetry(row))
        assertTrue(model.canRetry(row.copy(task = row.task.copy(state = "FAILED"))))

        model.retry(row)
        settle(worker, fx)

        assertEquals(listOf(row.task.version + 1), model.rows.map { it.task.version })
    }

    @Test
    fun deleteAsksAndDeletesTheShownVersionAndAConflictShowsItsTextAndReloads() {
        val row = loaded()
        val questions = mutableListOf<String>()
        model.confirm = { questions += it; false }
        model.delete(row)
        settle(worker, fx)
        assertEquals(1, model.rows.size)

        fake.editTask(row.task.id, TaskEditJson(row.task.version, "dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", planned))
        model.confirm = { questions += it; true }
        model.delete(row)
        settle(worker, fx)
        assertEquals(listOf("Die Aufgabe wurde inzwischen geändert. Die Liste zeigt jetzt den neuen Stand."), errors)
        assertEquals(listOf(row.task.version + 1), model.rows.map { it.task.version })

        model.delete(model.rows.single())
        settle(worker, fx)
        assertEquals(emptyList(), model.rows)
        assertEquals(List(3) { "Diese Aufgabe löschen?" }, questions)
    }

    @Test
    fun deleteAllNeedsAChannelInTheFilterAsksWithItsTitleAndDeletesAllOfIt() {
        val channel = channel()
        repeat(2) { task(channel) }
        model.load()
        settle(worker, fx)
        assertFalse(model.canDeleteAll())

        model.channelFilter.set(channel)
        assertTrue(model.canDeleteAll())
        val questions = mutableListOf<String>()
        model.confirm = { questions += it; true }
        model.deleteAll("Kanal")
        settle(worker, fx)

        assertEquals(listOf("Alle Aufgaben des Kanals Kanal löschen?"), questions)
        assertEquals(emptyList(), model.rows)
        assertEquals(emptyList(), (fake.tasks() as ClientResult.Success).value)
    }

    @Test
    fun actionsNeedASelectionWhereTheyActOnOneTaskAndAConnection() {
        val row = loaded()
        val failed = row.copy(task = row.task.copy(state = "FAILED"))

        assertEquals(TaskActions(new = true, edit = false, delete = false, retry = false, deleteAll = false), model.actions(null))
        assertEquals(TaskActions(new = true, edit = true, delete = true, retry = false, deleteAll = false), model.actions(row))
        assertEquals(TaskActions(new = true, edit = true, delete = true, retry = true, deleteAll = false), model.actions(failed))
        model.channelFilter.set(row.task.channel)
        assertTrue(model.actions(null).deleteAll)

        connection.connected.set(false)
        assertEquals(TaskActions(new = false, edit = false, delete = false, retry = false, deleteAll = false), model.actions(failed))
    }
}
