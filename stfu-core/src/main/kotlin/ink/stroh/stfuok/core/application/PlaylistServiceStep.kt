package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult

/**
 * The upload step PLAYLIST_SERVICE (DEC Q281, Q288, PS8 P4-P6): the playlist service's task adds the uploaded video to
 * its playlist once it is public. The service's channel is the one linked to the entry account's channel id (the
 * account id is the channel id, Q96).
 */
internal class PlaylistServiceStep(private val tasks: PlaylistTaskPort) {
    sealed interface Outcome {
        /** Done; [taskId] is the task the entry keeps from now on (null: none any more). */
        data class Succeeded(val taskId: Long?) : Outcome

        /** Worth another attempt, like a failed upload step. */
        data class Retry(val reason: String) : Outcome

        /** Not retried; the entry needs the user. */
        data class Failed(val error: JobError) : Outcome
    }

    /**
     * PS8 P6 (DEC Q254, Q322, Q323): with a task already, an open one follows the entry (updated, or deleted when the
     * route is direct or there is no playlist); a done one gets a new task only for another playlist.
     */
    fun run(entry: QueueEntry): Outcome {
        val playlist = entry.details.playlistId?.takeIf { it.isNotBlank() && entry.details.playlistViaService }
        val taskId = entry.playlistServiceTaskId ?: return playlist?.let { create(entry, it) } ?: Outcome.Succeeded(null)
        val state = when (val read = tasks.state(taskId)) {
            is PlaylistTaskResult.Done -> read.value
            is PlaylistTaskResult.Refused -> return playlist?.let { create(entry, it) } ?: Outcome.Succeeded(null)
            else -> return outcomeOf(read)
        }
        return when {
            playlist == null && state.done -> Outcome.Succeeded(null)
            playlist == null -> answer(tasks.delete(taskId)) { null }
            !state.done -> answer(tasks.update(taskId, entry.videoId.orEmpty(), playlist, entry.details.publishAt)) { taskId }
            state.playlistId != playlist -> create(entry, playlist)
            else -> Outcome.Succeeded(taskId)
        }
    }

    private fun <T> answer(result: PlaylistTaskResult<T>, taskId: (T) -> Long?): Outcome = when (result) {
        is PlaylistTaskResult.Done -> Outcome.Succeeded(taskId(result.value))
        else -> outcomeOf(result)
    }

    private fun create(entry: QueueEntry, playlist: String): Outcome {
        val channel = when (val found = tasks.channelOf(entry.accountId.value)) {
            is PlaylistTaskResult.Done -> found.value ?: return Outcome.Failed(JobError.PLAYLIST_SERVICE_CHANNEL_MISSING)
            else -> return outcomeOf(found)
        }
        return answer(tasks.create(channel, entry.videoId.orEmpty(), playlist, entry.details.publishAt)) { it }
    }

    private fun outcomeOf(failure: PlaylistTaskResult<*>): Outcome = when (failure) {
        PlaylistTaskResult.NotSetUp -> Outcome.Failed(JobError.PLAYLIST_SERVICE_NOT_SET_UP)
        is PlaylistTaskResult.TemporaryFailure -> Outcome.Retry(failure.reason)
        is PlaylistTaskResult.Refused -> Outcome.Retry(failure.code)
        is PlaylistTaskResult.Done -> error("not a failure")
    }
}
