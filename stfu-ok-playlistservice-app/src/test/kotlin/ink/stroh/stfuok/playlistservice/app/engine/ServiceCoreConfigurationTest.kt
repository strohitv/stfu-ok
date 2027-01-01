package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.adapter.credentials.OsTokenStoreOpener
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.domain.TaskState
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.FakeYouTube
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS5 test 11 (P10, DEC Q300): the core wired with PS3 and PS4; due tasks run once at start. */
class ServiceCoreConfigurationTest {
    @TempDir
    lateinit var folder: Path

    private val clock = MutableClock(Instant.parse("2026-12-24T10:00:00Z"))
    private val youTube = FakeYouTube()

    private fun runner() = ApplicationContextRunner()
        .withUserConfiguration(ServiceCoreConfiguration::class.java)
        .withPropertyValues(
            "stfuok.playlistservice.folder=$folder",
            "STFUOK_GOOGLE_CLIENT_ID=id-1",
            "STFUOK_GOOGLE_CLIENT_SECRET=secret-1",
        )
        .withBean("testClock", Clock::class.java, { clock }, { it.isPrimary = true })
        .withBean("testYouTube", YouTubePort::class.java, { youTube }, { it.isPrimary = true })
        .withBean("failingOpener", OsTokenStoreOpener::class.java, { OsTokenStoreOpener { throw SecretStoreException("no secure storage in this test") } }, { it.isPrimary = true })

    @Test
    fun `a task that became due while the service was off runs once at start`() {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//refresh"))
        youTube.videos["video000001"] = YouTubeResult.Ok(VideoInfo("Video", Privacy.PUBLIC, null))
        youTube.playlistsById["PLaaaaaaaaaaaa"] = YouTubeResult.Ok(PlaylistInfo("PLaaaaaaaaaaaa", "Liste"))
        runner().run { context ->
            val channel = assertIs<UseCaseResult.Success<*>>(context.getBean(ChannelPort::class.java).link(LinkRequest("c", "v", "http://127.0.0.1:1/")))
            val created = context.getBean(TaskPort::class.java).create(
                TaskInput((channel.value as ink.stroh.stfuok.playlistservice.core.domain.Channel).id, "video000001", "PLaaaaaaaaaaaa", clock.instant().plus(Duration.ofHours(1))),
            )
            assertIs<UseCaseResult.Success<*>>(created)
        }
        clock.advance(Duration.ofHours(2))

        runner().run { context ->
            val tasks = assertIs<UseCaseResult.Success<List<*>>>(context.getBean(TaskPort::class.java).list(TaskFilter())).value

            assertEquals(listOf(TaskState.DONE), tasks.map { (it as ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask).state })
            assertEquals(listOf("PLaaaaaaaaaaaa" to "video000001"), youTube.adds)
        }
    }
}
