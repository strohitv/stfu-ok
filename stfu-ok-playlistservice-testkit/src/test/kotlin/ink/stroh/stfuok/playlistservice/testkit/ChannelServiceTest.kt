package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import java.time.Instant
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.inbound.ErrorCode
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS2 tests 4-9: linking, listing and unlinking channels (DEC Q279, PS2 P6). */
class ChannelServiceTest {

    private val youTube = FakeYouTube()
    private val channels = InMemoryChannelRepository()
    private val tokens = InMemoryTokenStore()
    private val tasks = InMemoryTaskRepository()
    private val service = ChannelService(youTube, channels, tokens, tasks) {}
    private val request = LinkRequest("auth-code", "pkce-verifier", "http://127.0.0.1:50123/")

    @Test
    fun linkingPassesTheCodeToYouTubeAndStoresTheChannelAndItsCredential() {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Strohi", "credential-1"))

        val result = service.link(request)

        assertEquals(listOf(request), youTube.linkRequests)
        val channel = (result as UseCaseResult.Success).value
        assertEquals(Channel(channel.id, "Strohi", "UC-1"), channel)
        assertEquals(listOf(channel), channels.list())
        assertEquals("credential-1", tokens.load(channel.id))
    }

    @Test
    fun linkingAChannelAgainUpdatesTitleAndCredentialInsteadOfAddingIt() {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Strohi", "credential-1"))
        val first = (service.link(request) as UseCaseResult.Success).value
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Strohi TV", "credential-2"))

        val again = (service.link(request) as UseCaseResult.Success).value

        assertEquals(Channel(first.id, "Strohi TV", "UC-1"), again)
        assertEquals(listOf(again), channels.list())
        assertEquals("credential-2", tokens.load(first.id))
    }

    @Test
    fun aFailedLinkStoresNothingAndSaysWhatKindOfFailureItWas() {
        val expected = mapOf(
            YouTubeResult.Kind.TEMPORARY to ErrorCode.YOUTUBE_UNAVAILABLE,
            YouTubeResult.Kind.QUOTA to ErrorCode.QUOTA_EXCEEDED,
            YouTubeResult.Kind.PERMANENT to ErrorCode.SIGN_IN_FAILED,
            YouTubeResult.Kind.REVOKED to ErrorCode.SIGN_IN_FAILED,
        )
        for ((kind, code) in expected) {
            youTube.linkAnswer = YouTubeResult.Failed(kind, "reason of $kind")

            val result = service.link(request)

            assertEquals(UseCaseResult.Failure(code, "reason of $kind"), result)
        }
        assertEquals(emptyList(), channels.list())
    }

    @Test
    fun channelsAreListedWithTheirSignInState() {
        val ok = channels.add("Strohi", "UC-1")
        val revoked = channels.add("Second", "UC-2").copy(needsSignIn = true).also { channels.update(it) }

        assertEquals(UseCaseResult.Success(listOf(ok, revoked)), service.channels())
        assertEquals(false, ok.needsSignIn)
    }

    @Test
    fun thePlaylistsOfAChannelComeFromYouTubeInItsOrderOrTheFailureIsReported() {
        val channel = channels.add("Strohi", "UC-1")
        val listed = listOf(PlaylistInfo("PL-b", "Shorts"), PlaylistInfo("PL-a", "Let's Play"))
        youTube.playlists[channel.id] = YouTubeResult.Ok(listed)

        assertEquals(UseCaseResult.Success(listed), service.playlists(channel.id))

        youTube.playlists[channel.id] = YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "timeout")

        assertEquals(UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "99"), service.playlists(ChannelId(99)))
        assertEquals(UseCaseResult.Failure(ErrorCode.YOUTUBE_UNAVAILABLE, "timeout"), service.playlists(channel.id))
    }

    @Test
    fun unlinkingDeletesTheChannelItsTasksAndItsCredential() {
        val channel = channels.add("Strohi", "UC-1")
        val other = channels.add("Other", "UC-2")
        tokens.save(channel.id, "credential-1")
        tokens.save(other.id, "credential-2")
        tasks.add(task(channel.id))
        val kept = tasks.add(task(other.id))

        assertEquals(UseCaseResult.Success(Unit), service.unlink(channel.id))

        assertEquals(listOf(other), channels.list())
        assertEquals(listOf(kept), tasks.list())
        assertEquals(null, tokens.load(channel.id))
        assertEquals("credential-2", tokens.load(other.id))
        assertEquals(UseCaseResult.Failure(ErrorCode.CHANNEL_NOT_FOUND, "${channel.id.value}"), service.unlink(channel.id))
    }

    private fun task(channel: ChannelId) =
        PlaylistTask(TaskId.NEW, channel, "dQw4w9WgXcQ", "PL-playlist-1", Instant.EPOCH, changedAt = Instant.EPOCH)
}
