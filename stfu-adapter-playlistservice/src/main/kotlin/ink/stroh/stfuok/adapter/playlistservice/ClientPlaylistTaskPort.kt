package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskState
import ink.stroh.stfuok.playlistservice.api.TaskCreateJson
import ink.stroh.stfuok.playlistservice.api.TaskEditJson
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.HttpPlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import java.time.Instant

/**
 * PS8 P1: the upload step's [PlaylistTaskPort] on the PS6 client. [connection] is the stored one (PS7b), null when
 * the playlist service is not set up; [clients] builds a client for it.
 */
class ClientPlaylistTaskPort(
    private val connection: () -> PlaylistServiceConnection?,
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient = ::HttpPlaylistServiceClient,
) : PlaylistTaskPort {
    private fun <T> calling(call: (PlaylistServiceClient) -> PlaylistTaskResult<T>): PlaylistTaskResult<T> =
        connection()?.let { call(clients(it)) } ?: PlaylistTaskResult.NotSetUp

    override fun channelOf(youTubeChannelId: String) = calling { client ->
        client.channels().answer { channels -> channels.firstOrNull { it.youTubeChannelId == youTubeChannelId }?.id }
    }

    override fun create(channel: Long, videoId: String, playlistId: String, dueAt: Instant?) = calling { client ->
        client.createTask(TaskCreateJson(channel, videoId, playlistId, dueAt)).answer { it.id }
    }

    /** The edit needs the task's version (PS2 P5), so the task is read first. */
    override fun update(taskId: Long, videoId: String, playlistId: String, dueAt: Instant?) = calling { client ->
        when (val read = version(client, taskId)) {
            is PlaylistTaskResult.Done -> client.editTask(taskId, TaskEditJson(read.value, videoId, playlistId, dueAt)).answer { }
            else -> @Suppress("UNCHECKED_CAST") (read as PlaylistTaskResult<Unit>)
        }
    }

    override fun delete(taskId: Long) = calling { client ->
        when (val read = version(client, taskId)) {
            is PlaylistTaskResult.Done -> client.deleteTask(taskId, read.value).answer { }
            else -> @Suppress("UNCHECKED_CAST") (read as PlaylistTaskResult<Unit>)
        }
    }

    override fun state(taskId: Long) = calling { client ->
        when (val read = task(client, taskId)) {
            is PlaylistTaskResult.Done -> PlaylistTaskResult.Done(PlaylistTaskState(read.value.state == DONE, read.value.playlistId))
            else -> @Suppress("UNCHECKED_CAST") (read as PlaylistTaskResult<PlaylistTaskState>)
        }
    }

    private fun task(client: PlaylistServiceClient, taskId: Long) = when (val found = client.tasks(TaskQuery(ids = listOf(taskId)))) {
        is ClientResult.Success -> found.value.firstOrNull()?.let { PlaylistTaskResult.Done(it) } ?: PlaylistTaskResult.Refused(TASK_NOT_FOUND)
        is ClientResult.Failure -> failure(found.error)
    }

    private fun version(client: PlaylistServiceClient, taskId: Long): PlaylistTaskResult<Long> = when (val read = task(client, taskId)) {
        is PlaylistTaskResult.Done -> PlaylistTaskResult.Done(read.value.version)
        else -> @Suppress("UNCHECKED_CAST") (read as PlaylistTaskResult<Long>)
    }

    private fun <A, T> ClientResult<A>.answer(value: (A) -> T): PlaylistTaskResult<T> = when (this) {
        is ClientResult.Success -> PlaylistTaskResult.Done(value(this.value))
        is ClientResult.Failure -> failure(error)
    }

    /** Worth another attempt: unreachable, quota, YouTube or the service unavailable for now; everything else is refused. */
    private fun failure(error: ClientError): PlaylistTaskResult<Nothing> = when (error) {
        is ClientError.Unreachable -> PlaylistTaskResult.TemporaryFailure(error.reason)
        is ClientError.ServiceError ->
            if (error.category in TEMPORARY) PlaylistTaskResult.TemporaryFailure("${error.code}: ${error.detail}") else PlaylistTaskResult.Refused(error.code)
        ClientError.AccessDenied -> PlaylistTaskResult.Refused("ACCESS_DENIED")
        is ClientError.UnknownCertificate -> PlaylistTaskResult.Refused("CERTIFICATE_UNKNOWN")
        is ClientError.CertificateChanged -> PlaylistTaskResult.Refused("CERTIFICATE_CHANGED")
        is ClientError.IncompatibleVersion -> PlaylistTaskResult.Refused("INCOMPATIBLE_VERSION")
        is ClientError.InvalidAddress -> PlaylistTaskResult.Refused("INVALID_ADDRESS")
        is ClientError.UnexpectedAnswer -> PlaylistTaskResult.TemporaryFailure("unexpected answer ${error.status}")
    }

    private companion object {
        const val DONE = "DONE"
        const val TASK_NOT_FOUND = "TASK_NOT_FOUND"
        val TEMPORARY = setOf("QUOTA", "TEMPORARY_FAILURE")
    }
}
