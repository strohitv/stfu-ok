package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS8 items 4 and 5: the adapter's answers for the upload step. */
class ClientPlaylistTaskPortTest {
    private val service = FakePlaylistServiceClient()
    private val connection = PlaylistServiceConnection("localhost", service.accessKey)

    @Test
    fun clientErrorsAreTemporaryOrRefused() {
        val errors = listOf(
            ClientError.Unreachable("refused"),
            ClientError.ServiceError(503, "QUOTA_EXCEEDED", "QUOTA", "quota"),
            ClientError.ServiceError(503, "YOUTUBE_UNAVAILABLE", "TEMPORARY_FAILURE", "down"),
            ClientError.ServiceError(404, "CHANNEL_NOT_FOUND", "NOT_FOUND", "gone"),
            ClientError.AccessDenied,
            ClientError.CertificateChanged("A", "B"),
        )
        val answers = errors.map { error ->
            service.failNext(error)
            ClientPlaylistTaskPort({ connection }) { service }.channelOf("UC-1")
        }

        assertEquals(
            listOf(
                PlaylistTaskResult.TemporaryFailure("refused"),
                PlaylistTaskResult.TemporaryFailure("QUOTA_EXCEEDED: quota"),
                PlaylistTaskResult.TemporaryFailure("YOUTUBE_UNAVAILABLE: down"),
                PlaylistTaskResult.Refused("CHANNEL_NOT_FOUND"),
                PlaylistTaskResult.Refused("ACCESS_DENIED"),
                PlaylistTaskResult.Refused("CERTIFICATE_CHANGED"),
            ),
            answers,
        )
    }

    @Test
    fun anUpdateReadsTheTasksVersionAndADoneTaskIsTold() {
        val edits = mutableListOf<TaskEditJson>()
        val task = TaskJson(7, 1, "v", "p", Instant.EPOCH, "DONE", 1, 4, Instant.EPOCH, null, null, null, null, 0, null)
        val client = object : PlaylistServiceClient by service {
            override fun tasks(query: TaskQuery) = ClientResult.Success(listOf(task).filter { it.id in query.ids })
            override fun editTask(id: Long, edit: TaskEditJson): ClientResult<TaskJson> { edits += edit; return ClientResult.Success(task) }
        }
        val port = ClientPlaylistTaskPort({ connection }) { client }

        val updated = port.update(7, "v2", "p2", null)

        assertEquals(PlaylistTaskResult.Done(Unit), updated)
        assertEquals(listOf(TaskEditJson(4, "v2", "p2", null)), edits)
        assertEquals(PlaylistTaskResult.Done(ink.stroh.stfuok.core.port.outbound.PlaylistTaskState(true, "p")), port.state(7))
    }
}
