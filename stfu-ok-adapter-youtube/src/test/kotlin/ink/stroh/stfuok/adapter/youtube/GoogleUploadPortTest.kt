package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.NanoClock
import com.google.api.client.util.Sleeper
import com.google.api.services.youtube.model.Video
import com.google.gson.JsonParser
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.io.TempDir
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.Collections
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/** The video upload on the mock transport (spec/05, analysis/03 1.3, analysis/04, DEC B1-B4). */
class GoogleUploadPortTest {

    @TempDir
    lateinit var directory: Path

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-1",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val authorization = GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60)))
    private val log = RecordingLogger()

    /** Runs the callbacks at once on the upload's thread; one test holds them back like the core's executor. */
    private val direct = Executor(Runnable::run)

    /** The retry waits: the sleeper records them and moves the clock on, nothing really waits. */
    private val sleeps: MutableList<Long> = Collections.synchronizedList(mutableListOf())
    private val nanos = AtomicLong()
    private val clock = NanoClock { nanos.get() }
    private val sleeper = Sleeper { millis -> sleeps += millis; nanos.addAndGet(millis * 1_000_000) }
    private val port = GoogleUploadPort(authorization, callbacks = direct, clock = clock, sleeper = sleeper, jitter = 0.0, log = log)

    /** "progress <bytes>", "sent <bytes>" (only sent, DEC Q251) and "finished <outcome>", in the order the listener got them. */
    private val events = LinkedBlockingQueue<String>()
    private val listener = object : StepListener {
        override fun progress(progress: UploadProgress) {
            events += if (progress.resumeHandle == null && progress.sentBytes > progress.confirmedBytes) "sent ${progress.sentBytes}" else "progress ${progress.confirmedBytes}"
        }

        override fun finished(outcome: StepOutcome) {
            events += "finished $outcome"
        }
    }

    private fun video(name: String, size: Int): String =
        Files.write(directory.resolve(name), ByteArray(size) { (it % 251).toByte() }).toString()

    private fun request(file: String, details: VideoDetails = VideoDetails(title = "Folge 1"), limit: Long? = null) =
        StepRequest(AccountId("UC-1"), UploadStep.VIDEO, file, null, details, bandwidthLimit = limit)

    /** Every event up to the outcome; fails when no outcome comes within 10 s. */
    private fun eventsUntilFinished(): List<String> = buildList {
        while (true) {
            val event = events.poll(10, TimeUnit.SECONDS) ?: fail("no outcome within 10 s, got $this")
            add(event)
            if (event.startsWith("finished")) return@buildList
        }
    }

    /** analysis/03 1.3: the old app's fields, flags and headers; publishAt as an instant (deliberate difference). */
    @Test
    fun theInsertSendsEveryFieldAndOptionTheOldAppSent() {
        val file = video("Folge ä 1.mp4", 1000)
        val details = VideoDetails(
            title = "Folge 1", description = "Teil 1", tags = listOf("lp", "spiel"), category = "22", language = "en",
            license = License.CREATIVE_COMMONS, privacy = Privacy.PRIVATE, publishAt = Instant.parse("2026-12-14T17:00:00Z"),
            embeddable = false, publicStats = true, notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true,
        )

        port.start(request(file, details), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        val upload = google.uploads.single()
        val video = GsonFactory.getDefaultInstance().fromString(upload.metadata, Video::class.java)
        assertEquals(
            listOf("Folge 1", "Teil 1", listOf("lp", "spiel"), "22", "en", "en"),
            with(video.snippet) { listOf(title, description, tags, categoryId, defaultLanguage, defaultAudioLanguage) },
        )
        assertEquals(
            listOf("private", "creativeCommon", false, true, "2026-12-14T17:00:00.000Z", true),
            with(video.status) { listOf(privacyStatus, license, embeddable, publicStatsViewable, publishAt.toStringRfc3339(), selfDeclaredMadeForKids) },
        )
        assertEquals(
            listOf("resumable", "snippet,status,contentDetails", "false", "true", "true"),
            listOf("uploadType", "part", "notifySubscribers", "autoLevels", "stabilize").map { upload.query[it] },
        )
        assertEquals(
            listOf("Folge  1.mp4", "video/mp4", "1000"),
            listOf("slug", "x-upload-content-type", "x-upload-content-length").map { upload.headers[it] },
        )
        assertEquals(1000, upload.received.size())
    }


    /** analysis/03 1.3: category 20 and "de-de" when the video has none; unset fields and publishAt are not sent. */
    @Test
    fun aVideoWithoutCategoryAndLanguageGetsTheOldDefaultsAndUnsetFieldsAreNotSent() {
        port.start(request(video("a.mp4", 10), VideoDetails(title = "A")), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        val video = GsonFactory.getDefaultInstance().fromString(google.uploads.single().metadata, Video::class.java)
        assertEquals(listOf("20", "de-de", "de-de"), with(video.snippet) { listOf(categoryId, defaultLanguage, defaultAudioLanguage) })
        assertEquals(setOf("selfDeclaredMadeForKids"), video.status.keys)
    }


    /** analysis/03 1.3: the type by extension, case ignored; mkv and webm get video types (deliberate difference). */
    @Test
    fun theUploadTypeComesFromTheExtension() {
        val expected = linkedMapOf(
            "a.MP4" to "video/mp4", "a.m4v" to "video/x-m4v", "a.mov" to "video/quicktime", "a.avi" to "video/x-msvideo",
            "a.wmv" to "video/x-ms-wmv", "a.flv" to "video/x-flv", "a.mkv" to "video/x-matroska", "a.webm" to "video/webm",
            "a.mpg" to "video/mpeg", "a.mpeg" to "video/mpeg", "a.3gp" to "video/3gpp", "a.ts" to "video/mp2t",
            "a.xyz" to "application/octet-stream", "noextension" to "application/octet-stream",
        )

        expected.keys.forEach { name ->
            port.start(request(video(name, 10)), listener)
            eventsUntilFinished()
        }

        assertEquals(expected.values.toList(), google.uploads.map { it.headers["x-upload-content-type"] })
    }


    /** analysis/04 1.5, C7: the file goes in chunks; every chunk YouTube confirms is reported, then the video id. */
    @Test
    fun theFileGoesInChunksAndEveryConfirmedChunkIsReported() {
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024)

        chunked.start(request(video("a.mp4", 600 * 1024)), listener)

        assertEquals(listOf("progress 0", "progress 262144", "progress 524288", "progress 614400", "finished Succeeded(videoId=vid-1)"), eventsUntilFinished())
        assertEquals(
            listOf("bytes 0-262143/614400", "bytes 262144-524287/614400", "bytes 524288-614399/614400"),
            google.requests.filter { it.startsWith("PUT") }.map { it.substringAfter("upload_id=session-1 ") },
        )
        assertEquals((0 until 600 * 1024).map { (it % 251).toByte() }, google.uploads.single().received.toByteArray().toList())
    }


    /** spec/05, DEC C2, C3: the session address is the resume handle, told when the session starts and with every chunk. */
    @Test
    fun theSessionIsReportedWhenItStartsAndWithEveryConfirmedChunk() {
        val reported = Collections.synchronizedList(mutableListOf<UploadProgress>())
        val done = CompletableFuture<StepOutcome>()
        val recording = object : StepListener {
            override fun progress(progress: UploadProgress) {
                reported += progress
            }

            override fun finished(outcome: StepOutcome) {
                done.complete(outcome)
            }
        }

        GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024).start(request(video("a.mp4", 300 * 1024)), recording)

        assertEquals(StepOutcome.Succeeded("vid-1"), done.get(10, TimeUnit.SECONDS))
        val session = "https://youtube.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&upload_id=session-1"
        assertEquals(listOf(0L to session, 262144L to session, 307200L to session), reported.map { it.confirmedBytes to it.resumeHandle })
    }


    /** spec/05, analysis/03 Y8: with a handle the step asks how much YouTube has and sends only the rest, in that session. */
    @Test
    fun aStepWithAHandleAsksForTheStatusAndSendsOnlyTheRest() {
        val file = video("a.mp4", 600 * 1024)
        val bytes = Files.readAllBytes(Path.of(file))
        val handle = google.sessionWith(bytes.copyOf(262144))

        GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024).start(request(file).copy(resumeHandle = handle), listener)

        assertEquals(listOf("progress 262144", "progress 524288", "progress 614400", "finished Succeeded(videoId=vid-1)"), eventsUntilFinished())
        assertEquals(
            listOf("PUT bytes */614400", "PUT bytes 262144-524287/614400", "PUT bytes 524288-614399/614400"),
            google.requests.map { "${it.substringBefore(' ')} ${it.substringAfter("session-1 ")}" },
        )
        assertEquals(bytes.toList(), google.uploads.single().received.toByteArray().toList())
    }


    /** Google's resumable upload guide: a session without bytes answers 308 without Range; the file goes from 0 in it. */
    @Test
    fun aSessionWithoutBytesGetsTheWholeFileInThatSession() {
        val file = video("a.mp4", 1000)
        val handle = google.sessionWith(ByteArray(0))

        port.start(request(file).copy(resumeHandle = handle), listener)

        assertEquals(listOf("progress 0", "progress 1000", "finished Succeeded(videoId=vid-1)"), eventsUntilFinished())
        assertEquals(listOf("PUT bytes */1000", "PUT bytes 0-999/1000"), google.requests.map { "${it.substringBefore(' ')} ${it.substringAfter("session-1 ")}" })
    }


    /** spec/05, fixes R3: YouTube had the whole file but its answer was lost; the step ends with the video, no byte sent again. */
    @Test
    fun anUploadFinishedOnYouTubeEndsWithItsVideoWithoutSendingAgain() {
        val file = video("a.mp4", 1000)
        val handle = google.sessionWith(Files.readAllBytes(Path.of(file)))

        port.start(request(file).copy(resumeHandle = handle), listener)

        assertEquals(listOf("progress 1000", "finished Succeeded(videoId=vid-1)"), eventsUntilFinished())
        assertEquals(listOf("PUT bytes */1000"), google.requests.map { "${it.substringBefore(' ')} ${it.substringAfter("session-1 ")}" })
    }


    /**
     * spec/05, DEC C4: a session YouTube no longer knows (404, 410), refuses (other 4xx) or answers with an unreadable
     * range is gone: the step ends as SessionExpired without a new session, and the log tells why, never the address.
     */
    @Test
    fun aSessionThatIsGoneEndsAsSessionExpired() {
        val file = video("a.mp4", 1000)
        val answers = listOf(
            null,
            error(410, "gone", "Gone"),
            error(400, "badRequest", "Bad Request"),
            308 to "bytes=17",
        )

        val outcomes = answers.map { answer ->
            val handle = google.sessionWith(ByteArray(10))
            if (answer == null) google.expired += handle.substringAfter("upload_id=") else google.uploadAnswers += answer
            port.start(request(file).copy(resumeHandle = handle), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(4) { "finished SessionExpired" }, outcomes)
        assertEquals(emptyList(), google.requests.filter { it.startsWith("POST") })
        assertEquals(
            listOf("404 notFound: Not Found", "410 gone: Gone", "400 badRequest: Bad Request", "an unreadable range").map {
                "WARNING YouTube no longer has the upload session ($it); the upload starts over"
            },
            log.entries.filter { "session" in it },
        )
        assertEquals(emptyList(), log.entries.filter { "upload_id" in it || "session-" in it })
    }


    /** DEC C2: a stored handle that is no YouTube upload address is never called, so the token goes nowhere else. */
    @Test
    fun aHandleThatIsNoYouTubeUploadAddressIsNeverCalled() {
        val file = video("a.mp4", 1000)
        val handles = listOf(
            "http://youtube.googleapis.com/upload/youtube/v3/videos?upload_id=session-1",
            "https://evil.example/upload/youtube/v3/videos?upload_id=session-1",
            "https://youtube.googleapis.com.evil.example/upload/youtube/v3/videos?upload_id=session-1",
            "https://youtube.googleapis.com/upload/drive/v3/files?upload_id=session-1",
            "not an address",
        )

        val outcomes = handles.map { handle ->
            port.start(request(file).copy(resumeHandle = handle), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(5) { "finished SessionExpired" }, outcomes)
        assertEquals(emptyList(), google.requests)
        assertEquals(
            List(5) { "WARNING YouTube no longer has the upload session (the stored address is no YouTube upload address); the upload starts over" },
            log.entries.filter { "session (" in it },
        )
        assertEquals(emptyList(), log.entries.filter { "evil" in it || "upload_id" in it })
    }


    /**
     * E5 item 9: a status query that meets the quota waits for it, server errors and dropped connections are retried
     * and then end as Failed; the session stays, so the core resumes it later.
     */
    @Test
    fun theStatusQueryKeepsTheSessionOnQuotaAndServerOrNetworkFailures() {
        val file = video("a.mp4", 1000)
        val cases = listOf(
            listOf(error(403, "quotaExceeded")) to "QuotaExceeded",
            listOf(error(503, "backendError"), 0 to "") to "Succeeded(videoId=vid-1)",
            List(20) { error(503, "backendError", "Backend Error") } to "Failed(reason=503 backendError: Backend Error)",
            List(20) { 0 to "" } to "Failed(reason=SocketTimeoutException: Read timed out)",
        )

        val outcomes = cases.map { (answers, _) ->
            val handle = google.sessionWith(ByteArray(10))
            google.uploadAnswers.clear()
            google.uploadAnswers += answers
            port.start(request(file).copy(resumeHandle = handle), listener)
            eventsUntilFinished().last().removePrefix("finished ")
        }

        assertEquals(cases.map { it.second }, outcomes)
        assertEquals(emptyList(), google.requests.filter { it.startsWith("POST") })
        assertEquals(listOf(1000L, 1000) + List(2) { listOf(1000L, 2000, 4000, 8000, 16000, 32000, 32000, 32000) }.flatten(), sleeps)
    }


    /** DEC Q33e: a status query whose token Google refuses, even after a refresh, ends as AuthorizationFailed. */
    @Test
    fun aRefusedTokenEndsTheStatusQueryAsAuthorizationFailed() {
        val file = video("a.mp4", 1000)
        val handle = google.sessionWith(ByteArray(10))
        google.uploadAnswers += error(401, "authError", "Invalid Credentials")
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        port.start(request(file).copy(resumeHandle = handle), listener)

        assertEquals("finished AuthorizationFailed(reason=401 authError: Invalid Credentials)", eventsUntilFinished().last())
    }


    /** YouTube takes chunks in steps of 256 KiB: a configured size is rounded down to them, at least one step. */
    @Test
    fun aChunkSizeIsRoundedDownToStepsOf256KiBAndIsAtLeastOneStep() {
        listOf(300 * 1024, 100).forEach { size ->
            GoogleUploadPort(authorization, callbacks = direct, chunkSize = size).start(request(video("a.mp4", 600 * 1024)), listener)
            eventsUntilFinished()
        }

        val ranges = google.requests.filter { it.startsWith("PUT") }.map { it.substringAfter(" bytes ").substringBefore('/') }
        assertEquals(listOf("0-262143", "262144-524287", "524288-614399").let { it + it }, ranges)
    }


    private fun error(status: Int, reason: String, message: String = reason) =
        status to """{"error":{"code":$status,"message":"$message","errors":[{"reason":"$reason","message":"$message"}]}}"""

    /** analysis/03 1.4, DEC B2: the daily quota and the channel's upload limit wait for the reset like the old quota. */
    @Test
    fun quotaAndUploadLimitAnswersEndAsQuotaExceeded() {
        val outcomes = listOf("quotaExceeded", "dailyLimitExceeded", "uploadLimitExceeded").map { reason ->
            google.uploadAnswers += error(403, reason)
            port.start(request(video("a.mp4", 10)), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(3) { "finished QuotaExceeded" }, outcomes)
    }


    /** spec/05, DEC B4: a request YouTube rejects is sent once and ends as Rejected; the reason goes to the log. */
    @Test
    fun aRejectedRequestIsSentOnceAndItsReasonGoesToTheLog() {
        google.uploadAnswers += error(400, "invalidTitle", "The request metadata specifies an invalid video title.")

        port.start(request(video("a.mp4", 10)), listener)

        val reason = "400 invalidTitle: The request metadata specifies an invalid video title."
        assertEquals("finished Rejected(reason=$reason)", eventsUntilFinished().last())
        assertEquals(1, google.requests.count { it.startsWith("POST") })
        assertEquals(listOf("WARNING The YouTube step VIDEO did not succeed: Rejected(reason=$reason)"), log.entries)
    }


    /** DEC Q33e: a token Google no longer takes, not even after a refresh, ends as AuthorizationFailed. */
    @Test
    fun aRefusedTokenEndsAsAuthorizationFailed() {
        google.uploadAnswers += error(401, "authError", "Invalid Credentials")
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        port.start(request(video("a.mp4", 10)), listener)

        assertEquals("finished AuthorizationFailed(reason=401 authError: Invalid Credentials)", eventsUntilFinished().last())
    }


    /** A server error is retried in the same request after a wait that doubles from 1 s (E4a item 9). */
    @Test
    fun aServerErrorIsRetriedAfterAWait() {
        google.uploadAnswers += error(503, "backendError")

        port.start(request(video("a.mp4", 10)), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        assertEquals(listOf(1000L), sleeps)
    }


    /** After 2 minutes of waits (at most 32 s each) the step ends as Failed; the core's retry takes over. */
    @Test
    fun serverErrorsThatGoOnEndAsFailedAfterTwoMinutesOfWaits() {
        repeat(20) { google.uploadAnswers += error(503, "backendError", "Backend Error") }

        port.start(request(video("a.mp4", 10)), listener)

        assertEquals("finished Failed(reason=503 backendError: Backend Error)", eventsUntilFinished().last())
        assertEquals(listOf(1000L, 2000, 4000, 8000, 16000, 32000, 32000, 32000), sleeps)
    }


    /** A dropped connection is retried like a server error; when drops go on, the step ends as Failed. */
    @Test
    fun aDroppedConnectionIsRetriedAndEndsAsFailedWhenDropsGoOn() {
        google.uploadAnswers += 0 to ""
        port.start(request(video("a.mp4", 10)), listener)
        val once = eventsUntilFinished().last()
        repeat(20) { google.uploadAnswers += 0 to "" }
        port.start(request(video("b.mp4", 10)), listener)
        val goingOn = eventsUntilFinished().last()

        assertEquals(listOf("finished Succeeded(videoId=vid-1)", "finished Failed(reason=SocketTimeoutException: Read timed out)"), listOf(once, goingOn))
        assertEquals(listOf(1000L, 1000, 2000, 4000, 8000, 16000, 32000, 32000, 32000), sleeps)
    }


    /** A chunk that meets a server error goes on from the last byte YouTube confirmed; no byte is lost or doubled. */
    @Test
    fun aFailedChunkGoesOnFromTheLastConfirmedByte() {
        google.onChunk = { received -> if (received == 262144L) google.uploadAnswers += error(503, "backendError") }

        GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0)
            .start(request(video("a.mp4", 600 * 1024)), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        assertEquals((0 until 600 * 1024).map { (it % 251).toByte() }, google.uploads.single().received.toByteArray().toList())
        assertEquals(listOf(1000L), sleeps)
    }


    /** Google's guide: YouTube may keep fewer bytes of a chunk than it got; the upload goes on from its range. */
    @Test
    fun aChunkYouTubeKeptOnlyPartOfGoesOnFromItsRange() {
        val file = video("a.mp4", 600 * 1024)
        google.onChunk = { received -> if (received == 524288L) google.uploads.single().keepOnly(300_000) }

        GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024).start(request(file), listener)

        assertEquals(listOf("progress 0", "progress 262144", "progress 300000", "progress 562144", "progress 614400"), eventsUntilFinished().dropLast(1))
        assertEquals(Files.readAllBytes(Path.of(file)).toList(), google.uploads.single().received.toByteArray().toList())
    }


    /** spec/05: a session that ends while chunks go (404 or 410 on a chunk) is gone; the core starts the upload over. */
    @Test
    fun aSessionThatEndsWhileChunksGoEndsAsSessionExpired() {
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, log = log)
        val outcomes = listOf(404, 410).map { status ->
            google.onChunk = { received ->
                if (received == 262144L) {
                    if (status == 404) google.expired += "session-${google.uploads.size}" else google.uploadAnswers += error(410, "gone", "Gone")
                }
            }
            chunked.start(request(video("a.mp4", 600 * 1024)), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(2) { "finished SessionExpired" }, outcomes)
        assertEquals(
            listOf("404 notFound: Not Found", "410 gone: Gone").map { "WARNING YouTube no longer has the upload session ($it); the upload starts over" },
            log.entries.filter { "session (" in it },
        )
    }


    /** Google's guide: a 308 with Retry-After asks to wait before going on; at most 32 s, and only a number of seconds counts. */
    @Test
    fun aRetryAfterIsWaitedForAtMostThirtyTwoSeconds() {
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0)

        val outcomes = listOf("5", "120", "Wed, 21 Oct 2026 07:28:00 GMT").map { retryAfter ->
            google.onChunk = { received -> if (received == 262144L) google.nextRetryAfter = retryAfter }
            chunked.start(request(video("a.mp4", 600 * 1024)), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(3) { "finished Succeeded(videoId=vid-1)" }, outcomes)
        assertEquals(listOf(5000L, 32000), sleeps)
    }


    /** DEC Q35: a resumed upload counts only the bytes it sends against the limit: 352,256 B at 100,000 B/s. */
    @Test
    fun aResumedUploadCountsOnlyTheBytesItSendsAgainstTheLimit() {
        val file = video("a.mp4", 600 * 1024)
        val handle = google.sessionWith(Files.readAllBytes(Path.of(file)).copyOf(262144))
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0)

        chunked.start(request(file, limit = 100_000).copy(resumeHandle = handle), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        assertEquals(3523L, sleeps.sum())
    }


    /** C7: a resumed upload stops at the next read when cancelled; nothing follows and YouTube keeps what it has. */
    @Test
    fun aCancelledResumedUploadStopsAndNothingFollows() {
        val file = video("a.mp4", 600 * 1024)
        val handle = google.sessionWith(Files.readAllBytes(Path.of(file)).copyOf(262144))
        val threads = mutableListOf<Thread>()
        val chunked = GoogleUploadPort(
            authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0,
            runInBackground = { task -> threads += Thread.ofPlatform().start(task) },
        )
        val running = CompletableFuture<RunningStep>()
        google.onChunk = { received -> if (received == 524288L) running.get(10, TimeUnit.SECONDS).cancel() }

        running.complete(chunked.start(request(file).copy(resumeHandle = handle), listener))
        threads.single().join(10_000)

        assertEquals(listOf(false, listOf("progress 262144"), emptyList<Long>()), listOf(threads.single().isAlive, events.toList(), sleeps))
        assertEquals(524288, google.uploads.single().received.size())
    }


    /** spec/05: outcomes and log lines never show the token or the upload address of a running upload. */
    @Test
    fun noOutcomeOrLogLineShowsTheTokenOrTheUploadAddress() {
        google.onChunk = { received -> if (received == 262144L) repeat(20) { google.uploadAnswers += 0 to "" } }
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0, log = log)
        chunked.start(request(video("a.mp4", 600 * 1024)), listener)
        val dropped = eventsUntilFinished()
        google.uploadAnswers.clear()
        google.onChunk = { received -> if (received == 262144L) google.uploadAnswers += error(400, "badRequest", "Bad Request") }
        chunked.start(request(video("b.mp4", 600 * 1024)), listener)
        val rejected = eventsUntilFinished()

        val texts = dropped + rejected + log.entries
        assertEquals(listOf("Failed", "Rejected"), listOf(dropped, rejected).map { it.last().substringAfter("finished ").substringBefore('(') })
        assertEquals(emptyList(), texts.filter { "access-1" in it || "upload_id" in it || "session-" in it })
    }


    /** spec/05: also when resuming, outcomes and log lines never show the token or the session address. */
    @Test
    fun noOutcomeOrLogLineOfAResumeShowsTheTokenOrTheSessionAddress() {
        val file = video("a.mp4", 1000)
        val texts = listOf(List(20) { 0 to "" }, listOf(error(404, "notFound", "Not Found")), listOf(error(400, "badRequest", "Bad Request")), listOf(error(403, "quotaExceeded")))
            .flatMap { answers ->
                val handle = google.sessionWith(ByteArray(10))
                google.uploadAnswers.clear()
                google.uploadAnswers += answers
                port.start(request(file).copy(resumeHandle = handle), listener)
                eventsUntilFinished()
            } + log.entries

        assertEquals(listOf("Failed", "SessionExpired", "SessionExpired", "QuotaExceeded"), texts.filter { it.startsWith("finished") }.map { it.removePrefix("finished ").substringBefore('(') })
        assertEquals(emptyList(), texts.filter { "access-1" in it || "upload_id" in it || "session-" in it })
    }


    /** C7: a cancelled step stops at the next read of the file; no progress and no outcome follow, nothing is retried. */
    @Test
    fun aCancelledUploadStopsAndNothingFollows() {
        val threads = mutableListOf<Thread>()
        val chunked = GoogleUploadPort(
            authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0,
            runInBackground = { task -> threads += Thread.ofPlatform().start(task) },
        )
        val running = CompletableFuture<RunningStep>()
        google.onChunk = { received -> if (received == 262144L) running.get(10, TimeUnit.SECONDS).cancel() }

        running.complete(chunked.start(request(video("a.mp4", 600 * 1024)), listener))
        threads.single().join(10_000)

        assertEquals(listOf(false, listOf("progress 0"), emptyList<Long>()), listOf(threads.single().isAlive, events.toList(), sleeps))
        assertEquals(262144, google.uploads.single().received.size())
    }


    /** A network that stays down in the middle of an upload ends the step as Failed within the 2 minutes of waits. */
    @Test
    fun aNetworkThatStaysDownMidUploadEndsAsFailedWithinTwoMinutes() {
        google.onChunk = { received -> if (received == 262144L) repeat(10_000) { google.uploadAnswers += 0 to "" } }

        GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0)
            .start(request(video("a.mp4", 600 * 1024)), listener)

        assertEquals("finished Failed(reason=SocketTimeoutException: Read timed out)", eventsUntilFinished().last())
        assertEquals(listOf(1000L, 2000, 4000, 8000, 16000, 32000, 32000, 32000), sleeps)
    }


    /** DEC Q35, Q37: the file is read no faster than the request's limit; 300,000 B at 100,000 B/s take 3 s of waits. */
    @Test
    fun theFileIsReadNoFasterThanTheLimit() {
        port.start(request(video("a.mp4", 300_000), limit = 100_000), listener)

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        assertEquals(3000L, sleeps.sum())
        assertEquals((0 until 300_000).map { (it % 251).toByte() }, google.uploads.single().received.toByteArray().toList())
    }


    /** DEC Q251: bytes going out within a chunk are reported every 500 ms at most; 64 KiB pieces at 100,000 B/s. */
    @Test
    fun bytesSentWithinAChunkAreReported() {
        port.start(request(video("a.mp4", 300_000), limit = 100_000), listener)

        val events = eventsUntilFinished()

        assertEquals(listOf("sent 65536", "sent 131072", "sent 196608", "sent 262144"), events.filter { it.startsWith("sent") })
        assertEquals(listOf("progress 300000", "finished Succeeded(videoId=vid-1)"), events.takeLast(2))
    }

    /** DEC Q38: a new limit applies to the running upload at once and counts from the moment of the change. */
    @Test
    fun aChangedLimitAppliesAtOnceAndCountsFromTheChange() {
        val chunked = GoogleUploadPort(authorization, callbacks = direct, chunkSize = 256 * 1024, clock = clock, sleeper = sleeper, jitter = 0.0)
        val running = CompletableFuture<RunningStep>()
        google.onChunk = { received -> if (received == 262144L) running.get(10, TimeUnit.SECONDS).changeBandwidthLimit(100_000) }

        running.complete(chunked.start(request(video("a.mp4", 600 * 1024), limit = 1_000_000), listener))

        assertEquals("finished Succeeded(videoId=vid-1)", eventsUntilFinished().last())
        assertEquals(263L + 3523, sleeps.sum())
    }


    /** DEC Q31h: progress and outcome reach the listener only through the core's executor, in their order. */
    @Test
    fun progressAndOutcomeReachTheListenerOnlyThroughTheCoreExecutor() {
        val held = LinkedBlockingQueue<Runnable>()
        val threads = mutableListOf<Thread>()
        val chunked = GoogleUploadPort(
            authorization, callbacks = { task: Runnable -> held += task }, chunkSize = 256 * 1024,
            runInBackground = { task -> threads += Thread.ofPlatform().start(task) },
        )

        chunked.start(request(video("a.mp4", 300 * 1024)), listener)
        threads.single().join(10_000)
        val before = events.toList()
        held.forEach(Runnable::run)

        assertEquals(emptyList(), before)
        assertEquals(listOf("progress 0", "progress 262144", "progress 307200", "finished Succeeded(videoId=vid-1)"), events.toList())
    }


    /** C7: callbacks still waiting on the core's executor when the step is cancelled reach the listener no more. */
    @Test
    fun callbacksWaitingWhenTheStepIsCancelledAreDropped() {
        val held = LinkedBlockingQueue<Runnable>()
        val threads = mutableListOf<Thread>()
        val holding = GoogleUploadPort(
            authorization, callbacks = { task: Runnable -> held += task },
            runInBackground = { task -> threads += Thread.ofPlatform().start(task) },
        )

        val running = holding.start(request(video("a.mp4", 10)), listener)
        threads.single().join(10_000)
        running.cancel()
        held.forEach(Runnable::run)

        assertEquals(listOf(false, true), listOf(held.isEmpty(), events.isEmpty()))
    }


    /** The playlist service is disabled (ADD 6, DEC Q52); its step ends as Rejected without calling Google. */
    @Test
    fun theStepsOfLaterStepsEndAsRejectedWithoutCallingGoogle() {
        val others = listOf(UploadStep.PLAYLIST_SERVICE)

        val outcomes = others.map { step ->
            port.start(StepRequest(AccountId("UC-1"), step, video("a.mp4", 10), "vid-1", VideoDetails(title = "A")), listener)
            eventsUntilFinished().last()
        }

        assertEquals(others.map { "finished Rejected(reason=the YouTube adapter cannot run the step $it yet)" }, outcomes)
        assertEquals(emptyList(), google.requests)
    }


    private fun detailsRequest(details: VideoDetails, changed: Set<DetailField>, videoId: String? = "vid-1") =
        StepRequest(AccountId("UC-1"), UploadStep.DETAILS, "/videos/a.mp4", videoId, details, changedDetails = changed)

    /** A video as YouTube Studio left it, with a field the app does not manage. */
    private val onYouTube = """{"kind":"youtube#video","id":"vid-1","snippet":{"title":"Alt","description":"Aus dem Studio",""" +
        """"tags":["studio"],"categoryId":"22","defaultLanguage":"en","defaultAudioLanguage":"en","channelId":"UC-1"},""" +
        """"status":{"uploadStatus":"processed","privacyStatus":"private","license":"youtube","embeddable":true,""" +
        """"publicStatsViewable":true,"selfDeclaredMadeForKids":false,"containsSyntheticMedia":true}}"""

    /** "<method> <path> <sorted query>" of each call to Google. */
    private fun calls() = google.requests.map { request ->
        val url = java.net.URI(request.split(" ")[1])
        "${request.substringBefore(' ')} ${url.path} " + FakeGoogle.parameters(url.rawQuery).toSortedMap().map { (k, v) -> "$k=$v" }.joinToString(" ")
    }

    private fun json(text: String?) = JsonParser.parseString(text)

    /** SC17, analysis/03 3.4: the details step reads the video and puts only the changed fields over it; the rest stays. */
    @Test
    fun theDetailsStepChangesOnlyTheChangedFieldsOfTheVideo() {
        google.videos["vid-1"] = onYouTube

        port.start(detailsRequest(VideoDetails(title = "Neu", description = "Aus der Vorlage"), setOf(DetailField.TITLE)), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        assertEquals(listOf("GET /youtube/v3/videos id=vid-1 part=snippet,status", "PUT /youtube/v3/videos part=snippet,status"), calls())
        assertEquals(json(onYouTube.replace("\"Alt\"", "\"Neu\"")), json(google.videos["vid-1"]))
    }


    /** analysis/03 1.3, DEC B3: a changed field gets the value the insert sends; language sets both languages. */
    @Test
    fun eachChangedFieldGetsTheValueTheInsertSends() {
        google.videos["vid-1"] = onYouTube
        val details = VideoDetails(
            title = "Neu", description = "Aus der Vorlage", tags = listOf("lp", "neu"), category = "20", language = "de",
            license = License.CREATIVE_COMMONS, privacy = Privacy.UNLISTED, publishAt = Instant.parse("2026-12-14T17:00:00Z"),
            embeddable = false, publicStats = false, madeForKids = true,
        )

        port.start(detailsRequest(details, DetailField.entries.toSet()), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        val expected = json(onYouTube).asJsonObject.apply {
            with(getAsJsonObject("snippet")) {
                addProperty("title", "Neu")
                addProperty("description", "Aus der Vorlage")
                add("tags", json("""["lp","neu"]"""))
                addProperty("categoryId", "20")
                addProperty("defaultLanguage", "de")
                addProperty("defaultAudioLanguage", "de")
            }
            with(getAsJsonObject("status")) {
                addProperty("license", "creativeCommon")
                addProperty("privacyStatus", "unlisted")
                addProperty("publishAt", "2026-12-14T17:00:00.000Z")
                addProperty("embeddable", false)
                addProperty("publicStatsViewable", false)
                addProperty("selfDeclaredMadeForKids", true)
            }
        }
        assertEquals(expected, json(google.videos["vid-1"]))
    }


    /** analysis/03 1.3: unset category and language get the old defaults; an unset publish time removes the planned one. */
    @Test
    fun changedFieldsWithoutAValueGetTheOldDefaultsOrAreRemoved() {
        google.videos["vid-1"] = onYouTube.replace("\"license\"", "\"publishAt\":\"2026-12-14T17:00:00.000Z\",\"license\"")

        port.start(detailsRequest(VideoDetails(title = "Alt"), setOf(DetailField.CATEGORY, DetailField.LANGUAGE, DetailField.PUBLISH_AT)), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        val sent = json(google.videos["vid-1"]).asJsonObject
        assertEquals(
            listOf("20", "de-de", "de-de", null),
            listOf(
                sent["snippet"].asJsonObject["categoryId"].asString, sent["snippet"].asJsonObject["defaultLanguage"].asString,
                sent["snippet"].asJsonObject["defaultAudioLanguage"].asString, sent["status"].asJsonObject["publishAt"],
            ),
        )
    }


    /** A video that is gone from YouTube (deleted in the Studio) cannot get its details; asking again would not help. */
    @Test
    fun aVideoMissingOnYouTubeEndsTheDetailsStepAsRejected() {
        port.start(detailsRequest(VideoDetails(title = "Neu"), setOf(DetailField.TITLE)), listener)

        assertEquals("finished Rejected(reason=the video vid-1 is not on the channel)", eventsUntilFinished().last())
        assertEquals(listOf("GET /youtube/v3/videos id=vid-1 part=snippet,status"), calls())
    }


    /** The details step needs the id from the video step; without one it calls nobody. */
    @Test
    fun aDetailsStepWithoutVideoIdEndsAsRejectedWithoutCallingGoogle() {
        port.start(detailsRequest(VideoDetails(title = "Neu"), setOf(DetailField.TITLE), videoId = null), listener)

        assertEquals("finished Rejected(reason=the step DETAILS needs the id of the uploaded video)", eventsUntilFinished().last())
        assertEquals(emptyList(), google.requests)
    }


    /**
     * E4b item 15: the details step's answers map like the insert's: quota and upload limit wait, other 4xx are
     * rejected, server errors and dropped connections are retried within the request; a read that worked is not repeated.
     */
    @Test
    fun theAnswersOfTheDetailsStepMapLikeThoseOfTheUpload() {
        val listed = 200 to """{"items":[$onYouTube]}"""
        val cases = listOf(
            listOf(error(403, "quotaExceeded")) to "QuotaExceeded",
            listOf(listed, error(403, "uploadLimitExceeded")) to "QuotaExceeded",
            listOf(listed, error(400, "invalidCategoryId", "bad category")) to "Rejected(reason=400 invalidCategoryId: bad category)",
            listOf(error(503, "backendError"), 0 to "", listed, error(500, "internalError")) to "Succeeded(videoId=null)",
            List(20) { error(503, "backendError", "Backend Error") } to "Failed(reason=503 backendError: Backend Error)",
        )

        val outcomes = cases.map { (answers, _) ->
            google.videos["vid-1"] = onYouTube
            google.videoAnswers.clear()
            google.videoAnswers += answers
            port.start(detailsRequest(VideoDetails(title = "Neu"), setOf(DetailField.TITLE)), listener)
            eventsUntilFinished().last().removePrefix("finished ")
        }

        assertEquals(cases.map { it.second }, outcomes)
        assertEquals(listOf(1000L, 2000, 1000) + listOf(1000L, 2000, 4000, 8000, 16000, 32000, 32000, 32000), sleeps)
    }


    /** DEC Q33e: a token Google refuses, even after a refresh, ends the details step as AuthorizationFailed. */
    @Test
    fun aRefusedTokenEndsTheDetailsStepAsAuthorizationFailed() {
        google.videoAnswers += error(401, "authError", "Invalid Credentials")
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        port.start(detailsRequest(VideoDetails(title = "Neu"), setOf(DetailField.TITLE)), listener)

        assertEquals("finished AuthorizationFailed(reason=401 authError: Invalid Credentials)", eventsUntilFinished().last())
    }


    /** Whatever goes wrong, the core gets an outcome: an unexpected exception ends the step as Failed. */
    @Test
    fun anUnexpectedExceptionEndsTheStepAsFailed() {
        port.start(request("bad\u0000name.mp4"), listener)

        assertEquals("finished Failed(reason=InvalidPathException)", eventsUntilFinished().last())
    }

    private fun playlistRequest(playlistId: String? = "PL-1", videoId: String? = "vid-1") =
        StepRequest(AccountId("UC-1"), UploadStep.PLAYLIST, "/videos/a.mp4", videoId, VideoDetails(title = "A", playlistId = playlistId))

    /** analysis/03 Y10, ADD 6: the playlist step adds the uploaded video to the playlist of its details. */
    @Test
    fun thePlaylistStepAddsTheVideoToThePlaylist() {
        port.start(playlistRequest(), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        assertEquals(listOf("POST /youtube/v3/playlistItems part=snippet"), calls())
        assertEquals(
            json("""{"snippet":{"playlistId":"PL-1","resourceId":{"kind":"youtube#video","videoId":"vid-1"}}}"""),
            json(google.playlistItems.single()),
        )
    }

    /** DEC Q102: YouTube refuses a video that is already in the playlist; the step's goal is met, so it succeeds. */
    @Test
    fun aVideoAlreadyInThePlaylistEndsThePlaylistStepAsSucceeded() {
        google.playlistAnswers += error(409, "videoAlreadyInPlaylist", "The video is already in the playlist")

        port.start(playlistRequest(), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        assertEquals(listOf("INFO The video vid-1 is already in the playlist PL-1"), log.entries)
    }

    /**
     * DEC Q102, B4: the playlist step's other answers map like those of the other steps: quota waits, a missing or full
     * playlist and any other 4xx (also a 409 for another reason) are rejected, server errors and dropped connections
     * are retried within the request.
     */
    @Test
    fun theAnswersOfThePlaylistStepMapLikeThoseOfTheOtherSteps() {
        val cases = listOf(
            listOf(error(403, "quotaExceeded")) to "QuotaExceeded",
            listOf(error(404, "playlistNotFound", "no playlist")) to "Rejected(reason=404 playlistNotFound: no playlist)",
            listOf(error(403, "playlistContainsMaximumNumberOfVideos", "full")) to "Rejected(reason=403 playlistContainsMaximumNumberOfVideos: full)",
            listOf(error(409, "conflict", "other")) to "Rejected(reason=409 conflict: other)",
            listOf(error(503, "backendError"), 0 to "") to "Succeeded(videoId=null)",
        )

        val outcomes = cases.map { (answers, _) ->
            google.playlistAnswers.clear()
            google.playlistAnswers += answers
            port.start(playlistRequest(), listener)
            eventsUntilFinished().last().removePrefix("finished ")
        }

        assertEquals(cases.map { it.second }, outcomes)
        assertEquals(listOf(1000L, 2000), sleeps)
    }

    /** DEC Q33e: a token Google refuses, even after a refresh, ends the playlist step as AuthorizationFailed. */
    @Test
    fun aRefusedTokenEndsThePlaylistStepAsAuthorizationFailed() {
        google.playlistAnswers += error(401, "authError", "Invalid Credentials")
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        port.start(playlistRequest(), listener)

        assertEquals("finished AuthorizationFailed(reason=401 authError: Invalid Credentials)", eventsUntilFinished().last())
    }

    /** Like the details step: without the video id or a playlist the step calls nobody (the core skips the latter). */
    @Test
    fun aPlaylistStepWithoutVideoIdOrPlaylistEndsAsRejectedWithoutCallingGoogle() {
        val outcomes = listOf(playlistRequest(videoId = null), playlistRequest(playlistId = null), playlistRequest(playlistId = " ")).map {
            port.start(it, listener)
            eventsUntilFinished().last()
        }

        assertEquals(
            listOf("the step PLAYLIST needs the id of the uploaded video", "the step PLAYLIST needs a playlist", "the step PLAYLIST needs a playlist")
                .map { "finished Rejected(reason=$it)" },
            outcomes,
        )
        assertEquals(emptyList(), google.requests)
    }

    private fun thumbnailRequest(file: String, videoId: String? = "vid-1", limit: Long? = null) =
        StepRequest(AccountId("UC-1"), UploadStep.THUMBNAIL, "/videos/a.mp4", videoId, VideoDetails(title = "A", thumbnail = file), bandwidthLimit = limit)

    /** An image file of [size] bytes that starts with [header]. */
    private fun image(name: String, header: ByteArray, size: Int): String =
        Files.write(directory.resolve(name), header + ByteArray(size - header.size) { (it % 251).toByte() }).toString()

    /** SC2, analysis/03 Y9: the thumbnail goes to YouTube unchanged, with the type of its content. */
    @Test
    fun theThumbnailStepSendsTheImageUnchanged() {
        val file = image("bild.png", PNG, 1000)

        port.start(thumbnailRequest(file), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        val sent = google.thumbnails.single()
        assertEquals(listOf("vid-1", "image/png"), listOf(sent.query["videoId"], sent.contentType))
        assertEquals(Files.readAllBytes(Path.of(file)).toList(), sent.bytes.toList())
    }

    /** DEC Q103: the type comes from the content, not from the file name. */
    @Test
    fun aJpegIsSentAsJpegWhateverItsName() {
        port.start(thumbnailRequest(image("bild.png", JPEG, 500)), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        assertEquals("image/jpeg", google.thumbnails.single().contentType)
    }

    /** DEC Q103, Q104: YouTube takes only JPEG and PNG; anything else is rejected before a call. */
    @Test
    fun aThumbnailThatIsNoJpegOrPngIsRejectedWithoutCallingGoogle() {
        val gif = image("bild.jpg", "GIF89a".toByteArray(), 500)

        port.start(thumbnailRequest(gif), listener)

        assertEquals("finished Rejected(reason=the thumbnail $gif is no JPEG or PNG image)", eventsUntilFinished().last())
        assertEquals(emptyList(), google.requests)
    }

    /** DEC Q103: YouTube takes 4 bytes to 50 MiB; the file is checked before it is read or sent. */
    @Test
    fun aThumbnailOutsideFourBytesToFiftyMebibytesIsRejectedWithoutCallingGoogle() {
        val tiny = image("tiny.jpg", JPEG, 3)
        val huge = image("huge.png", PNG, 8).also { RandomAccessFile(it, "rw").use { file -> file.setLength(MAX_THUMBNAIL + 1) } }

        val outcomes = listOf(tiny, huge).map {
            port.start(thumbnailRequest(it), listener)
            eventsUntilFinished().last()
        }

        assertEquals(
            listOf("$tiny has 3 bytes", "$huge has ${MAX_THUMBNAIL + 1} bytes")
                .map { "finished Rejected(reason=the thumbnail $it, YouTube takes 4 bytes to 50 MiB)" },
            outcomes,
        )
        assertEquals(emptyList(), google.requests)
    }

    @Test
    fun thumbnailsOfFourBytesAndOfFiftyMebibytesAreSent() {
        val smallest = image("smallest.jpg", JPEG, 4)
        val largest = image("largest.png", PNG, 8).also { RandomAccessFile(it, "rw").use { file -> file.setLength(MAX_THUMBNAIL) } }

        val outcomes = listOf(smallest, largest).map {
            port.start(thumbnailRequest(it), listener)
            eventsUntilFinished().last()
        }

        assertEquals(List(2) { "finished Succeeded(videoId=null)" }, outcomes)
        assertEquals(listOf(4, MAX_THUMBNAIL.toInt()), google.thumbnails.map { it.bytes.size })
    }

    /** DEC Q37: the global limit applies to the thumbnail too; the file is read no faster than it. */
    @Test
    fun theThumbnailIsReadNoFasterThanTheLimit() {
        port.start(thumbnailRequest(image("bild.png", PNG, 300_000), limit = 100_000), listener)

        assertEquals("finished Succeeded(videoId=null)", eventsUntilFinished().last())
        assertEquals(3000L, sleeps.sum())
    }

    /**
     * DEC Q103, Q104: YouTube's refusals of the image (400 invalidImage, 413 uploadTooLarge) and of custom thumbnails
     * for the channel (403 forbidden) are rejected; quota waits; server errors and dropped connections are retried.
     */
    @Test
    fun theAnswersOfTheThumbnailStepMapLikeThoseOfTheOtherSteps() {
        val cases = listOf(
            listOf(error(400, "invalidImage", "bad image")) to "Rejected(reason=400 invalidImage: bad image)",
            listOf(error(413, "uploadTooLarge", "too large")) to "Rejected(reason=413 uploadTooLarge: too large)",
            listOf(error(403, "forbidden", "no custom thumbnails")) to "Rejected(reason=403 forbidden: no custom thumbnails)",
            listOf(error(403, "quotaExceeded")) to "QuotaExceeded",
            listOf(error(503, "backendError"), 0 to "") to "Succeeded(videoId=null)",
        )
        val file = image("bild.png", PNG, 100)

        val outcomes = cases.map { (answers, _) ->
            google.thumbnailAnswers.clear()
            google.thumbnailAnswers += answers
            port.start(thumbnailRequest(file), listener)
            eventsUntilFinished().last().removePrefix("finished ")
        }

        assertEquals(cases.map { it.second }, outcomes)
        assertEquals(listOf(1000L, 2000), sleeps)
    }

    /** DEC B4: Rejected is for requests that would fail again; "too many requests" (429) is worth another attempt. */
    @Test
    fun tooManyThumbnailsRecentlyEndsAsFailedForALaterAttempt() {
        google.thumbnailAnswers += error(429, "uploadRateLimitExceeded", "too many thumbnails")

        port.start(thumbnailRequest(image("bild.png", PNG, 100)), listener)

        assertEquals("finished Failed(reason=429 uploadRateLimitExceeded: too many thumbnails)", eventsUntilFinished().last())
    }

    /** Like the details step: without the video id or a thumbnail the step calls nobody (the core skips the latter). */
    @Test
    fun aThumbnailStepWithoutVideoIdOrThumbnailEndsAsRejectedWithoutCallingGoogle() {
        val file = image("bild.png", PNG, 100)
        val requests = listOf(
            thumbnailRequest(file, videoId = null),
            thumbnailRequest(file).let { it.copy(details = it.details.copy(thumbnail = null)) },
        )

        val outcomes = requests.map {
            port.start(it, listener)
            eventsUntilFinished().last()
        }

        assertEquals(
            listOf("the step THUMBNAIL needs the id of the uploaded video", "the step THUMBNAIL needs a thumbnail").map { "finished Rejected(reason=$it)" },
            outcomes,
        )
        assertEquals(emptyList(), google.requests)
    }

    private companion object {
        const val MAX_THUMBNAIL = 50L * 1024 * 1024
        val PNG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
    }
}
