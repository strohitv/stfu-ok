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

    fun run(entry: QueueEntry): Outcome {
        val playlist = entry.details.playlistId?.takeIf { it.isNotBlank() } ?: return Outcome.Succeeded(entry.playlistServiceTaskId)
        val channel = when (val found = tasks.channelOf(entry.accountId.value)) {
            is PlaylistTaskResult.Done -> found.value ?: return Outcome.Failed(JobError.PLAYLIST_SERVICE_CHANNEL_MISSING)
            else -> return outcomeOf(found)
        }
        return when (val created = tasks.create(channel, entry.videoId.orEmpty(), playlist, entry.details.publishAt)) {
            is PlaylistTaskResult.Done -> Outcome.Succeeded(created.value)
            else -> outcomeOf(created)
        }
    }

    private fun outcomeOf(failure: PlaylistTaskResult<*>): Outcome = when (failure) {
        PlaylistTaskResult.NotSetUp -> Outcome.Failed(JobError.PLAYLIST_SERVICE_NOT_SET_UP)
        is PlaylistTaskResult.TemporaryFailure -> Outcome.Retry(failure.reason)
        is PlaylistTaskResult.Refused -> Outcome.Retry(failure.code)
        is PlaylistTaskResult.Done -> error("not a failure")
    }
}
