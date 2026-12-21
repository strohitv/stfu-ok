package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.ErrorCode
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult

/** The channel use cases of the playlist service. */
class ChannelService(
    private val youTube: YouTubePort,
    private val channels: ChannelRepository,
    private val tokens: TokenStore,
    private val tasks: TaskRepository,
    private val dueTasks: DueTasks,
) : ChannelPort {

    override fun link(request: LinkRequest): UseCaseResult<Channel> {
        val linked = when (val answer = youTube.link(request)) {
            is YouTubeResult.Ok -> answer.value
            is YouTubeResult.Failed -> return UseCaseResult.Failure(answer.errorCode(), answer.safeReason)
        }
        val known = channels.findByYouTubeChannelId(linked.youTubeChannelId)
        val channel = if (known == null) {
            channels.add(linked.title, linked.youTubeChannelId)
        } else {
            known.copy(title = linked.title, needsSignIn = false).also { channels.update(it) }
        }
        tokens.save(channel.id, linked.credential)
        dueTasks.changed()
        return UseCaseResult.Success(channel)
    }

    override fun channels(): UseCaseResult<List<Channel>> = UseCaseResult.Success(channels.list())

    override fun playlists(channel: ChannelId): UseCaseResult<List<PlaylistInfo>> {
        if (channels.find(channel) == null) return UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${channel.value}")
        return when (val answer = youTube.playlists(channel)) {
            is YouTubeResult.Ok -> UseCaseResult.Success(answer.value)
            is YouTubeResult.Failed -> UseCaseResult.Failure(answer.errorCode(), answer.safeReason)
        }
    }

    override fun unlink(channel: ChannelId): UseCaseResult<Unit> {
        if (channels.find(channel) == null) return UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${channel.value}")
        tasks.deleteByChannel(channel)
        tokens.delete(channel)
        channels.delete(channel)
        return UseCaseResult.Success(Unit)
    }

    private fun YouTubeResult.Failed.errorCode(): ErrorCode = when (kind) {
        YouTubeResult.Kind.TEMPORARY -> ErrorCode.YOUTUBE_UNAVAILABLE
        YouTubeResult.Kind.QUOTA -> ErrorCode.QUOTA_EXCEEDED
        YouTubeResult.Kind.PERMANENT, YouTubeResult.Kind.REVOKED -> ErrorCode.SIGN_IN_FAILED
    }
}
