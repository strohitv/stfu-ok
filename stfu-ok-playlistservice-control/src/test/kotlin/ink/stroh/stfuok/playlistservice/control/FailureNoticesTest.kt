package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.api.TaskErrorJson
import ink.stroh.stfuok.playlistservice.api.TaskJson
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.WindowTexts
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q303 (a), Q318 (a): the control program tells of failed tasks with desktop notices. */
class FailureNoticesTest {
    @TempDir
    lateinit var folder: Path

    private val clock = MutableClock(Instant.parse("2026-12-25T10:00:00Z"))
    private val queries = mutableListOf<TaskQuery>()
    private var failed = listOf<TaskJson>()
    private var refusing = false
    private val log = RecordingLogger()
    private var enabled = true
    private val service = FakePlaylistServiceClient()
    private val client = object : PlaylistServiceClient by service {
        override fun tasks(query: TaskQuery): ClientResult<List<TaskJson>> {
            queries += query
            if (refusing) return ClientResult.Failure(ink.stroh.stfuok.playlistservice.client.ClientError.Unreachable("refused"))
            return ClientResult.Success(failed.filter { query.changedAfter == null || it.changedAt.isAfter(query.changedAfter) })
        }
    }
    private val shown = mutableListOf<Pair<String, String>>()
    private val ticker = ManualTicker()

    private fun notices(locale: Locale = Locale.GERMAN) = FailureNotices(
        ControlTexts(locale), ErrorTexts(WindowTexts(locale)), folder, clock,
        connection = { Result.success(PlaylistServiceConnection("localhost", "k")) }, clients = { client }, log = log, enabled = { enabled },
    ) { title, text -> shown += title to text }

    private fun task(id: Long, changed: String, video: String? = "Folge $id") = TaskJson(
        id, 1, "v$id", "p1", Instant.parse(changed), "FAILED", 3, 1, Instant.parse(changed), video, "Playlist", TaskErrorJson("VIDEO_NOT_FOUND", ""), null, 0, null,
    )

    @Test
    fun everyMinuteTheNewFailuresAreReadAndEachIsShownOnce() {
        val notices = notices()
        notices.start(ticker)
        failed = listOf(task(1, "2026-12-25T10:00:30Z"))
        clock.advance(Duration.ofMinutes(1))
        ticker.tick()
        ticker.tick()

        assertEquals(listOf(Duration.ofSeconds(60)), ticker.periods)
        assertEquals(listOf("FAILED"), queries.first().states)
        assertEquals(1, shown.size)
        assertEquals("Playlist-Aufgabe fehlgeschlagen", shown.single().first)
        assertEquals(true, shown.single().second.startsWith("Folge 1 → Playlist: "), shown.single().second)
    }

    @Test
    fun moreThanFiveAtOnceGiveFiveAndOneForTheRest() {
        val notices = notices()
        notices.check()
        failed = (1L..8L).map { task(it, "2026-12-25T10:00:0${it}Z") }
        clock.advance(Duration.ofMinutes(1))

        notices.check()

        assertEquals(6, shown.size)
        assertEquals("Playlist-Aufgabe fehlgeschlagen" to "und 3 weitere fehlgeschlagene Aufgaben", shown.last())
    }

    @Test
    fun theLastCheckIsStoredSoARestartRepeatsNothingButShowsWhatFailedMeanwhile() {
        val first = notices()
        first.check()
        failed = listOf(task(1, "2026-12-25T10:00:30Z"))
        clock.advance(Duration.ofMinutes(1))
        first.check()
        failed = failed + task(2, "2026-12-25T10:05:00Z")
        clock.advance(Duration.ofMinutes(10))

        notices().check()

        assertEquals(listOf("Folge 1", "Folge 2"), shown.map { it.second.substringBefore(" →") })
    }

    @Test
    fun aServiceThatDoesNotAnswerGivesNoNoticeOneLogLineAndIsAskedAgain() {
        val notices = notices()
        notices.check()
        failed = listOf(task(1, "2026-12-25T10:00:30Z"))
        refusing = true
        clock.advance(Duration.ofMinutes(1))
        notices.check()
        notices.check()
        val whileDown = shown.toList()
        refusing = false

        notices.check()

        assertEquals(emptyList(), whileDown)
        assertEquals(1, shown.size)
        assertEquals(listOf("WARNING The failed tasks could not be read: Unreachable(reason=refused)"), log.entries)
    }

    @Test
    fun switchedOffNoticesAskTheServiceNothing() {
        enabled = false
        val notices = notices()
        notices.check()
        clock.advance(Duration.ofMinutes(1))

        notices.check()

        assertEquals(emptyList(), queries)
        assertEquals(false, ControlSettings().noticesOff)
    }

    @Test
    fun theNoticesSpeakGermanAndEnglishWithTheTasksErrorText() {
        val texts = listOf(Locale.GERMAN, Locale.ENGLISH).map { locale ->
            shown.clear()
            java.nio.file.Files.deleteIfExists(folder.resolve("notices.properties"))
            val notices = notices(locale)
            notices.check()
            failed = listOf(task(7, clock.instant().plusSeconds(30).toString(), video = null))
            clock.advance(Duration.ofHours(1))
            notices.check()
            shown.single()
        }

        val german = ErrorTexts(WindowTexts(Locale.GERMAN)).taskError("VIDEO_NOT_FOUND", "")
        val english = ErrorTexts(WindowTexts(Locale.ENGLISH)).taskError("VIDEO_NOT_FOUND", "")
        assertEquals("Playlist-Aufgabe fehlgeschlagen" to "v7 → Playlist: $german", texts[0])
        assertEquals("Playlist task failed" to "v7 → Playlist: $english", texts[1])
    }
}
