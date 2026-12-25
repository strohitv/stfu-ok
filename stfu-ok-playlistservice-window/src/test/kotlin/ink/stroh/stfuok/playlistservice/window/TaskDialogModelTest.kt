package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS7a items 26-29, P7 (DEC Q287): the task dialog. */
class TaskDialogModelTest {
    private val fake = FakePlaylistServiceClient()

    /** The fake, recording what the dialog sends. */
    private val client = object : PlaylistServiceClient by fake {
        val created = mutableListOf<TaskCreateJson>()
        val edited = mutableListOf<Pair<Long, TaskEditJson>>()

        override fun createTask(task: TaskCreateJson): ClientResult<TaskJson> = fake.createTask(task).also { created += task }

        override fun editTask(id: Long, edit: TaskEditJson): ClientResult<TaskJson> = fake.editTask(id, edit).also { edited += id to edit }
    }
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val texts = WindowTexts(Locale.GERMAN)
    private val zone = ZoneId.of("Europe/Berlin")
    private val connection = ConnectionModel(fake, "pi.local", texts, worker, fx)
    private var saved = 0

    private fun channel(): ChannelJson {
        fake.youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//r"))
        return (fake.link(LinkJson("c", "v", "http://127.0.0.1:1")) as ClientResult.Success).value
    }

    private fun dialog(channels: List<ChannelJson>, editing: TaskRow? = null) =
        TaskDialogModel(client, texts, worker, fx, connection, zone, channels, editing).apply { onSaved = { saved++ } }

    @Test
    fun aNewTaskOffersTheChannelsAndLoadsThePlaylistsOfTheChosenOne() {
        val channel = channel()
        fake.youTube.playlists[ChannelId(channel.id)] = YouTubeResult.Ok(listOf(PlaylistInfo("PL-1", "Musik")))
        val model = dialog(listOf(channel))

        assertEquals(listOf(channel), model.channels)
        model.channel.set(channel)
        settle(worker, fx)
        assertEquals(listOf(PlaylistJson("PL-1", "Musik")), model.playlists)
        assertEquals("", model.playlistError.get())

        fake.failNext(ClientError.ServiceError(503, "YOUTUBE_UNAVAILABLE", "TEMPORARY_FAILURE", "down"))
        model.channel.set(null)
        model.channel.set(channel)
        settle(worker, fx)
        assertEquals(emptyList(), model.playlists)
        assertEquals("YouTube ist gerade nicht erreichbar. Versuche es später noch einmal.", model.playlistError.get())
    }

    @Test
    fun savingSendsTheChosenPlaylistsIdOrTheTypedTextAndTheTimeOfTheSystemZone() {
        val channel = channel()
        val model = dialog(listOf(channel))
        model.channel.set(channel)
        settle(worker, fx)

        model.video.set("https://youtu.be/dQw4w9WgXcQ")
        model.playlistChoice.set(PlaylistJson("PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", "Musik"))
        model.immediately.set(true)
        model.save()
        settle(worker, fx)

        model.playlistChoice.set(null)
        model.playlistText.set("https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf")
        model.immediately.set(false)
        model.time.set(LocalDateTime.of(2099, 1, 1, 11, 0))
        model.save()
        settle(worker, fx)

        assertEquals(
            listOf(
                TaskCreateJson(channel.id, "https://youtu.be/dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", null),
                TaskCreateJson(channel.id, "https://youtu.be/dQw4w9WgXcQ", "https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", Instant.parse("2099-01-01T10:00:00Z")),
            ),
            client.created,
        )
        assertEquals(2, saved)
    }

    @Test
    fun editingFillsTheDialogFromTheRowAndSendsAnEditWithItsVersion() {
        val channel = channel()
        val task = (fake.createTask(TaskCreateJson(channel.id, "dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", Instant.parse("2099-01-01T10:00:00Z"))) as ClientResult.Success).value
        val row = TaskRow.of(task.copy(playlistTitle = "Musik"), texts, zone)

        val model = dialog(listOf(channel), editing = row)
        settle(worker, fx)

        assertEquals(channel, model.channel.get())
        assertFalse(model.channelChangeable)
        assertEquals("dQw4w9WgXcQ", model.video.get())
        assertEquals(PlaylistJson("PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", "Musik"), model.playlistChoice.get())
        assertFalse(model.immediately.get())
        assertEquals(LocalDateTime.of(2099, 1, 1, 11, 0), model.time.get())
        assertTrue(dialog(listOf(channel)).channelChangeable)

        model.time.set(LocalDateTime.of(2099, 1, 2, 11, 0))
        model.save()
        settle(worker, fx)

        assertEquals(listOf(task.id to TaskEditJson(task.version, "dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", Instant.parse("2099-01-02T10:00:00Z"))), client.edited)
        assertEquals(1, saved)
    }

    @Test
    fun aRefusalKeepsTheDialogOpenWithItsTextAndAConflictAlsoReloadsTheList() {
        val channel = channel()
        val model = dialog(listOf(channel))
        var conflicts = 0
        model.onConflict = { conflicts++ }
        model.channel.set(channel)
        model.video.set("no video")
        model.playlistText.set("PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf")
        model.save()
        settle(worker, fx)
        assertEquals("Das Video ist kein YouTube-Link und keine Video-Id.", model.error.get())
        assertEquals(0, saved)

        val task = (fake.createTask(TaskCreateJson(channel.id, "dQw4w9WgXcQ", "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", Instant.parse("2099-01-01T10:00:00Z"))) as ClientResult.Success).value
        val edit = dialog(listOf(channel), editing = TaskRow.of(task, texts, zone))
        edit.onConflict = { conflicts++ }
        fake.retryTask(task.id, task.version)
        edit.save()
        settle(worker, fx)
        assertEquals("Die Aufgabe wurde inzwischen geändert. Die Liste zeigt jetzt den neuen Stand.", edit.error.get())
        assertEquals(1, conflicts)
        assertEquals(0, saved)
    }
}
