package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.googleapis.media.MediaHttpUploader
import com.google.api.client.http.HttpBackOffIOExceptionHandler
import com.google.api.client.http.HttpBackOffUnsuccessfulResponseHandler
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.EmptyContent
import com.google.api.client.http.GenericUrl
import com.google.api.client.http.HttpRequest
import com.google.api.client.http.HttpResponse
import com.google.api.client.http.json.JsonHttpContent
import com.google.api.client.util.DateTime
import com.google.api.client.util.ExponentialBackOff
import com.google.api.client.util.NanoClock
import com.google.api.client.util.Sleeper
import com.google.api.services.youtube.YouTube
import com.google.api.services.youtube.model.PlaylistItem
import com.google.api.services.youtube.model.PlaylistItemSnippet
import com.google.api.services.youtube.model.ResourceId
import com.google.api.services.youtube.model.Video
import com.google.api.services.youtube.model.VideoSnippet
import com.google.api.services.youtube.model.VideoStatus
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import java.io.EOFException
import java.io.IOException
import java.net.URI
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import kotlin.math.ceil
import java.nio.file.Path
import java.util.concurrent.Executor

/**
 * The upload port on YouTube (spec/05, analysis/03 1.3, analysis/04): the video step is a resumable videos.insert
 * with every field and option the old app sent; the details step changes only the edited fields (SC17). Each step
 * runs on its own background thread. The playlist step adds the video to its
 * playlist (E6a), the thumbnail step sends the thumbnail unchanged (E6b).
 */
class GoogleUploadPort(
    private val google: GoogleAuthorization,
    /** The core's executor (DEC Q31h): progress and outcome reach the listener only through it. */
    private val callbacks: Executor,
    /** The bytes sent per request, rounded down to steps of 256 KiB, at least one; each confirmed chunk is progress. */
    chunkSize: Int = MediaHttpUploader.DEFAULT_CHUNK_SIZE,
    /** Clock and sleeper of every wait (retries and the bandwidth limit); random spread of the retry waits. */
    private val clock: NanoClock = NanoClock.SYSTEM,
    private val sleeper: Sleeper = Sleeper.DEFAULT,
    private val jitter: Double = ExponentialBackOff.DEFAULT_RANDOMIZATION_FACTOR,
    private val runInBackground: (Runnable) -> Unit = { Thread.ofVirtual().name("youtube-upload").start(it) },
    private val log: System.Logger = System.getLogger(GoogleUploadPort::class.java.name),
) : UploadPort {

    /** The chunk size in use: the configured one rounded down to steps of 256 KiB, at least one step. */
    val chunkSize = maxOf(chunkSize / STEP * STEP, STEP)

    override fun start(request: StepRequest, listener: StepListener): RunningStep {
        val step = Step(listener, callbacks, request.bandwidthLimit, clock, sleeper)
        runInBackground {
            val outcome = try {
                upload(request, step)
            } catch (e: Exception) {
                log.log(System.Logger.Level.WARNING, "The YouTube step ${request.step} failed unexpectedly", e)
                StepOutcome.Failed(e.javaClass.simpleName)
            }
            if (!step.cancelled) {
                if (outcome !is StepOutcome.Succeeded) log.log(System.Logger.Level.WARNING, "The YouTube step {0} did not succeed: {1}", request.step, outcome)
                step.finished(outcome)
            }
        }
        return step
    }

    /**
     * A running step: its file is read no faster than [limit] bytes per second (null for no limit); after [cancel]
     * its file reads fail and its listener hears nothing more.
     */
    /** One chunk of the video, read from the file while it is sent, so the limit and the shown progress follow the network (DEC Q251). */
    private class ChunkContent(
        type: String,
        private val file: Path,
        private val from: Long,
        private val length: Int,
        private val step: Step,
    ) : com.google.api.client.http.AbstractHttpContent(type) {
        override fun getLength(): Long = length.toLong()

        override fun retrySupported(): Boolean = true

        override fun writeTo(out: java.io.OutputStream) = step.stream(file, from, length, out)
    }

    private class Step(
        private val listener: StepListener,
        private val callbacks: Executor,
        private var limit: Long?,
        private val clock: NanoClock,
        private val sleeper: Sleeper,
    ) : RunningStep {
        @Volatile
        var cancelled = false
            private set

        override fun cancel() {
            cancelled = true
        }

        @Synchronized
        override fun changeBandwidthLimit(bytesPerSecond: Long?) {
            limit = bytesPerSecond
            windowStart = clock.nanoTime()
            windowBytes = 0
        }

        fun progress(progress: UploadProgress) {
            lastReport = clock.nanoTime()
            tell { listener.progress(progress) }
        }

        /** When the last progress went out (nanoseconds of [clock]). */
        @Volatile
        private var lastReport = clock.nanoTime()

        /** Bytes going out within a chunk: shown at most every [SENT_INTERVAL_NANOS], never stored (DEC Q251). */
        private fun sent(sentBytes: Long, confirmedBytes: Long) {
            if (clock.nanoTime() - lastReport >= SENT_INTERVAL_NANOS) progress(UploadProgress(confirmedBytes, null, sentBytes))
        }

        fun finished(outcome: StepOutcome) = tell { listener.finished(outcome) }

        /** On the core's executor, and only if the step is still not cancelled when it gets there. */
        private fun tell(callback: () -> Unit) {
            if (!cancelled) callbacks.execute { if (!cancelled) callback() }
        }

        /** [length] bytes of [file] from byte [from], read no faster than the limit; fails once the step is cancelled. */
        fun chunk(file: Path, from: Long, length: Int): ByteArray =
            java.io.ByteArrayOutputStream(length).also { stream(file, from, length, it, reportSent = false) }.toByteArray()

        /**
         * Writes [length] bytes of [file] from byte [from] to [out] in pieces of at most [PIECE] bytes, no faster than
         * the limit; with [reportSent] the bytes sent so far are progress (DEC Q251). Fails once the step is cancelled.
         */
        fun stream(file: Path, from: Long, length: Int, out: java.io.OutputStream, reportSent: Boolean = true) {
            val piece = ByteArray(minOf(length, PIECE))
            FileChannel.open(file).use { channel ->
                channel.position(from)
                var got = 0
                while (got < length) {
                    if (cancelled) throw IOException("the upload was cancelled")
                    val allowed = allow(minOf(length - got, piece.size))
                    val read = channel.read(ByteBuffer.wrap(piece, 0, allowed.bytes))
                    count(allowed, read)
                    if (read < 0) throw EOFException("the video file ended before its size")
                    out.write(piece, 0, read)
                    got += read
                    if (reportSent) sent(from + got, from)
                }
            }
        }

        /** The bytes counted against the limit since [windowStart] (nanoseconds of [clock]). */
        private var windowStart = clock.nanoTime()
        private var windowBytes = 0L

        /** A read of at most [bytes]; [counted] when they were counted against the limit before the read. */
        private class Allowance(val bytes: Int, val counted: Boolean)

        /** Waits until the next read is within the limit: at most one second's worth. */
        private fun allow(wanted: Int): Allowance {
            val (allowance, wait) = next(wanted)
            if (wait > 0) sleeper.sleep(wait)
            return allowance
        }

        /** The next read and the milliseconds to wait before it; the wait happens outside the lock. */
        @Synchronized
        private fun next(wanted: Int): Pair<Allowance, Long> {
            val limit = limit
            if (limit == null) return Allowance(wanted, counted = false) to 0L
            val bytes = minOf(wanted.toLong(), limit).toInt()
            windowBytes += bytes
            val due = windowStart + windowBytes * 1_000_000_000.0 / limit
            return Allowance(bytes, counted = true) to ceil((due - clock.nanoTime()) / 1_000_000.0).toLong()
        }

        /** A short read gives back what it did not take. */
        @Synchronized
        private fun count(allowance: Allowance, read: Int) {
            val got = maxOf(read, 0)
            if (allowance.counted) windowBytes = maxOf(windowBytes - (allowance.bytes - got), 0)
        }
    }

    private fun upload(request: StepRequest, step: Step): StepOutcome {
        val call = try {
            when (request.step) {
                UploadStep.VIDEO -> insert(request, step)
                UploadStep.DETAILS -> changeDetails(request, step)
                UploadStep.PLAYLIST -> addToPlaylist(request, step)
                UploadStep.THUMBNAIL -> setThumbnail(request, step)
                else -> return StepOutcome.Rejected("the YouTube adapter cannot run the step ${request.step} yet")
            }
        } catch (e: GoogleJsonResponseException) {
            return outcomeOf(e)
        }
        return when (call) {
            is GoogleCall.Done -> call.value
            is GoogleCall.AuthorizationRequired -> StepOutcome.AuthorizationFailed(call.reason)
            is GoogleCall.Temporary -> StepOutcome.Failed(call.reason)
        }
    }

    /** analysis/03 1.4, DEC B2: quota and the channel's upload limit wait for the reset; a 429 is tried again later. */
    private fun outcomeOf(e: GoogleJsonResponseException): StepOutcome {
        val reason = e.details?.errors?.firstOrNull()?.reason
        return when {
            e.statusCode == 403 && reason in QUOTA_REASONS -> StepOutcome.QuotaExceeded
            e.statusCode == 401 -> StepOutcome.AuthorizationFailed(textOf(e))
            e.statusCode == TOO_MANY_REQUESTS -> StepOutcome.Failed(textOf(e))
            e.statusCode in 400..499 -> StepOutcome.Rejected(textOf(e))
            else -> StepOutcome.Failed(textOf(e))
        }
    }

    /**
     * Server errors and network failures are retried in the same request after waits that double from 1 s to at
     * most 32 s, for at most 2 minutes. A 401 is still the credential's, which refreshes the token. A cancelled
     * [step] is not retried.
     */
    private fun retryWithin(request: HttpRequest, step: Step, beforeRetry: (HttpRequest) -> Unit = {}) {
        val backOff = ExponentialBackOff.Builder()
            .setInitialIntervalMillis(1_000)
            .setMultiplier(2.0)
            .setMaxIntervalMillis(MAX_WAIT_MILLIS.toInt())
            .setMaxElapsedTimeMillis(120_000)
            .setRandomizationFactor(jitter)
            .setNanoClock(clock)
            .build()
        val credential = request.unsuccessfulResponseHandler
        val serverErrors = HttpBackOffUnsuccessfulResponseHandler(backOff).setSleeper(sleeper)
        request.setUnsuccessfulResponseHandler { sent, response, retry ->
            credential?.handleResponse(sent, response, retry) == true ||
                serverErrors.handleResponse(sent, response, retry).also { if (it) beforeRetry(sent) }
        }
        val networkFailures = HttpBackOffIOExceptionHandler(backOff).setSleeper(sleeper)
        request.setIOExceptionHandler { sent, retry ->
            (!step.cancelled && networkFailures.handleIOException(sent, retry)).also { if (it) beforeRetry(sent) }
        }
    }

    /** Status, reason and YouTube's message; never the request, which holds the upload address. */
    private fun textOf(e: GoogleJsonResponseException) = "${e.statusCode} ${e.details?.errors?.firstOrNull()?.reason}: ${e.details?.message}"

    private fun insert(request: StepRequest, step: Step): GoogleCall<StepOutcome> {
        val file = Path.of(request.videoFile)
        val handle = request.resumeHandle
        if (handle != null && !isYouTubeUploadAddress(handle)) return GoogleCall.Done(sessionGone("the stored address is no YouTube upload address"))
        return google.withYouTube(request.accountId, { retryWithin(it, step) }) { youTube ->
            val size = Files.size(file)
            request.resumeHandle?.let { handle -> return@withYouTube Session(youTube, GenericUrl(handle), file, size, step).resume() }
            val session = startSession(youTube, request.details, file, size)
                ?: return@withYouTube StepOutcome.Failed("YouTube gave no address for the upload session")
            Session(youTube, session, file, size, step).apply { report(0) }.sendFrom(0)
        }
    }

    /** The session is gone: the core starts the upload over with a notice (spec/05); the address is never logged. */
    private fun sessionGone(reason: String): StepOutcome {
        log.log(System.Logger.Level.WARNING, "YouTube no longer has the upload session ({0}); the upload starts over", reason)
        return StepOutcome.SessionExpired
    }

    /** analysis/03 Y6: starts a resumable session with the video's metadata and gives its address (DEC C1). */
    private fun startSession(youTube: YouTube, details: VideoDetails, file: Path, size: Long): GenericUrl? {
        val metadata = youTube.videos().insert(PARTS, videoOf(details))
            .setNotifySubscribers(details.notifySubscribers)
            .setAutoLevels(details.autoLevels)
            .setStabilize(details.stabilize)
        val url = metadata.buildHttpRequestUrl().apply {
            rawPath = "/upload$rawPath"
            set("uploadType", "resumable")
        }
        val start = youTube.requestFactory.buildPostRequest(url, JsonHttpContent(youTube.jsonFactory, metadata.jsonContent))
        start.headers.set("Slug", slugOf(file)).set("X-Upload-Content-Type", mediaTypeOf(file)).set("X-Upload-Content-Length", size)
        val response = answer(youTube, start)
        return try {
            response.headers.location?.let(::GenericUrl)
        } finally {
            response.disconnect()
        }
    }

    /**
     * [request]'s answer, also 308; any other unsuccessful answer is thrown as [GoogleJsonResponseException], after
     * the retries the request's handlers made. A 308 is never followed as a redirect.
     */
    private fun answer(youTube: YouTube, request: HttpRequest): HttpResponse {
        request.setThrowExceptionOnExecuteError(false).setFollowRedirects(false).setParser(youTube.objectParser)
        val response = request.execute()
        if (response.isSuccessStatusCode || response.statusCode == RESUME_INCOMPLETE) return response
        throw GoogleJsonResponseException.from(youTube.jsonFactory, response)
    }

    private sealed interface SessionState

    /** YouTube has the whole file; also when a status query finds an upload whose answer was lost (spec/05, R3). */
    private class Finished(val videoId: String) : SessionState

    /** YouTube needs the file from [nextByte] on: after "bytes=0-n" it is n + 1, without a range 0. */
    private class Confirmed(val nextByte: Long) : SessionState

    /** The session is gone; [reason] is for the log. */
    private class Lost(val reason: String) : SessionState

    /**
     * The resumable session at [address] for [file] of [size] bytes (analysis/03 Y7, Y8): sends the file in chunks;
     * a chunk that meets a server error or a network failure is followed, after the wait, by a status query, and the
     * upload goes on from the byte YouTube confirmed.
     */
    private inner class Session(
        private val youTube: YouTube,
        private var address: GenericUrl,
        private val file: Path,
        private val size: Long,
        private val step: Step,
    ) {
        /** Asks YouTube how much of the file it has (analysis/03 Y8) and sends the rest. */
        fun resume(): StepOutcome {
            val query = youTube.requestFactory.buildPutRequest(address, EmptyContent())
            query.headers.contentRange = "bytes */$size"
            retryWithin(query, step)
            val state = try {
                stateAfter(answer(youTube, query))
            } catch (e: GoogleJsonResponseException) {
                if (!isGone(e)) throw e
                Lost(textOf(e))
            }
            return when (state) {
                is Finished -> state.outcome()
                is Confirmed -> {
                    report(state.nextByte)
                    sendFrom(state.nextByte)
                }
                is Lost -> state.outcome()
            }
        }

        /** DEC C4: a status query refused with a 4xx other than authorization or quota finds the session gone. */
        private fun isGone(e: GoogleJsonResponseException) = e.statusCode in 400..499 && e.statusCode != 401 && outcomeOf(e) != StepOutcome.QuotaExceeded

        private fun Lost.outcome(): StepOutcome = sessionGone(reason)

        /** Sends the file from byte [from] to its end; every chunk YouTube confirms is progress. */
        fun sendFrom(from: Long): StepOutcome {
            var confirmed = from
            while (true) {
                val length = minOf(chunkSize.toLong(), size - confirmed).toInt()
                val put = youTube.requestFactory.buildPutRequest(address, ChunkContent(mediaTypeOf(file), file, confirmed, length, step))
                put.headers.contentRange = if (length == 0) "bytes */$size" else "bytes $confirmed-${confirmed + length - 1}/$size"
                retryWithin(put, step) { retry -> asStatusQuery(retry) }
                val state = try {
                    stateAfter(answer(youTube, put))
                } catch (e: GoogleJsonResponseException) {
                    if (e.statusCode !in SESSION_GONE) throw e
                    Lost(textOf(e))
                }
                when (state) {
                    is Finished -> return state.outcome()
                    is Confirmed -> {
                        confirmed = state.nextByte
                        report(confirmed)
                    }
                    is Lost -> return state.outcome()
                }
            }
        }

        /** YouTube has the whole file: the last progress and the video. */
        private fun Finished.outcome(): StepOutcome {
            report(size)
            return StepOutcome.Succeeded(videoId)
        }

        /** What [response] says about the upload; a session YouTube moved is followed (as the library did). */
        private fun stateAfter(response: HttpResponse): SessionState = try {
            if (response.isSuccessStatusCode) {
                Finished(response.parseAs(Video::class.java).id)
            } else {
                response.headers.location?.let { address = GenericUrl(it) }
                waitAsAskedBy(response)
                val range = response.headers.range
                if (range == null) Confirmed(0) else RANGE.matchEntire(range)?.let { Confirmed(it.groupValues[1].toLong() + 1) } ?: Lost("an unreadable range")
            }
        } finally {
            response.disconnect()
        }

        /** Google's guide: a 308 may ask with Retry-After (in seconds) to wait before going on; at most 32 s. */
        private fun waitAsAskedBy(response: HttpResponse) {
            val seconds = response.headers.getFirstHeaderStringValue("Retry-After")?.trim()?.toLongOrNull() ?: return
            if (seconds > 0) sleeper.sleep(minOf(seconds * 1000, MAX_WAIT_MILLIS))
        }

        /** The session address is the opaque resume handle (spec/05, DEC C2, C3); it is never logged. */
        fun report(confirmed: Long) = step.progress(UploadProgress(confirmed, address.build()))

        /** After a failure the request is retried as a status query (analysis/03 Y8). */
        private fun asStatusQuery(request: HttpRequest) {
            request.content = EmptyContent()
            request.headers.contentRange = "bytes */$size"
        }
    }

    /**
     * SC17, analysis/03 3.4: reads the video and puts only the changed fields over it, with the values the insert
     * would send; the other fields, also those the app does not manage, stay as they are on YouTube.
     */
    private fun changeDetails(request: StepRequest, step: Step): GoogleCall<StepOutcome> {
        val videoId = request.videoId ?: return GoogleCall.Done(StepOutcome.Rejected("the step ${request.step} needs the id of the uploaded video"))
        return google.withYouTube(request.accountId, { retryWithin(it, step) }) { youTube ->
            val found = youTube.videos().list(DETAIL_PARTS).setId(listOf(videoId)).execute().items.firstOrNull()
                ?: return@withYouTube StepOutcome.Rejected("the video $videoId is not on the channel")
            val wanted = videoOf(request.details)
            request.changedDetails.forEach { field -> copy(field, wanted, found) }
            youTube.videos().update(DETAIL_PARTS, found).execute()
            StepOutcome.Succeeded()
        }
    }

    /** SC2, analysis/03 Y9: sends the thumbnail file unchanged, read no faster than the step's limit (DEC Q37). */
    private fun setThumbnail(request: StepRequest, step: Step): GoogleCall<StepOutcome> {
        val videoId = request.videoId ?: return GoogleCall.Done(StepOutcome.Rejected("the step ${request.step} needs the id of the uploaded video"))
        val file = request.details.thumbnail?.takeIf { it.isNotBlank() }?.let(Path::of)
            ?: return GoogleCall.Done(StepOutcome.Rejected("the step ${request.step} needs a thumbnail"))
        val size = Files.size(file)
        if (size !in THUMBNAIL_SIZES) return GoogleCall.Done(StepOutcome.Rejected("the thumbnail $file has $size bytes, YouTube takes 4 bytes to 50 MiB"))
        val bytes = step.chunk(file, 0, size.toInt())
        val type = imageTypeOf(bytes) ?: return GoogleCall.Done(StepOutcome.Rejected("the thumbnail $file is no JPEG or PNG image"))
        return google.withYouTube(request.accountId, { retryWithin(it, step) }) { youTube ->
            youTube.thumbnails().set(videoId, ByteArrayContent(type, bytes))
                .setDisableGZipContent(true)
                .apply { mediaHttpUploader.isDirectUploadEnabled = true }
                .execute()
            StepOutcome.Succeeded()
        }
    }

    /** analysis/03 Y10, ADD 6: adds the uploaded video to the playlist of its details; DEC Q102: one already there counts. */
    private fun addToPlaylist(request: StepRequest, step: Step): GoogleCall<StepOutcome> {
        val videoId = request.videoId ?: return GoogleCall.Done(StepOutcome.Rejected("the step ${request.step} needs the id of the uploaded video"))
        val playlistId = request.details.playlistId?.takeIf { it.isNotBlank() }
            ?: return GoogleCall.Done(StepOutcome.Rejected("the step ${request.step} needs a playlist"))
        return google.withYouTube(request.accountId, { retryWithin(it, step) }) { youTube ->
            val item = PlaylistItem().setSnippet(
                PlaylistItemSnippet()
                    .setPlaylistId(playlistId)
                    .setResourceId(ResourceId().setKind("youtube#video").setVideoId(videoId)),
            )
            try {
                youTube.playlistItems().insert(SNIPPET, item).execute()
            } catch (e: GoogleJsonResponseException) {
                if (e.statusCode != 409 || e.details?.errors?.firstOrNull()?.reason != ALREADY_IN_PLAYLIST) throw e
                log.log(System.Logger.Level.INFO, "The video {0} is already in the playlist {1}", videoId, playlistId)
            }
            StepOutcome.Succeeded()
        }
    }

    private companion object {
        /** analysis/03 Y10: the part a playlist item is inserted with. */
        val SNIPPET = listOf("snippet")

        /** DEC Q102: YouTube's reason for a video that is already in the playlist. */
        const val ALREADY_IN_PLAYLIST = "videoAlreadyInPlaylist"

        /** analysis/03 1.3: contentDetails is asked for although nothing of it is sent. */
        val PARTS = listOf("snippet", "status", "contentDetails")

        /** analysis/03 Y11: the parts the details step reads and changes. */
        val DETAIL_PARTS = listOf("snippet", "status")

        const val STEP = MediaHttpUploader.MINIMUM_CHUNK_SIZE

        /** The Range of a 308: YouTube has the bytes from 0 to the number. */
        val RANGE = Regex("bytes=0-(\\d+)")

        /** The answers to a chunk that say the session ended (spec/05; 410 as Google's other upload services send it). */
        val SESSION_GONE = setOf(404, 410)

        /** The longest single wait of a step: between retries and after a Retry-After. */
        const val MAX_WAIT_MILLIS = 32_000L

        /** The bytes read and sent at a time; also the step of the shown progress within a chunk (DEC Q251). */
        const val PIECE = 64 * 1024

        /** Bytes sent within a chunk are shown at most twice a second (DEC Q251). */
        const val SENT_INTERVAL_NANOS = 500_000_000L

        /** "Resume Incomplete": YouTube has a part of the file. */
        const val RESUME_INCOMPLETE = 308

        val QUOTA_REASONS = setOf("quotaExceeded", "dailyLimitExceeded", "uploadLimitExceeded")

        /** "Too many requests" (thumbnails.set: uploadRateLimitExceeded) is worth a later attempt, not a rejection (DEC B4). */
        const val TOO_MANY_REQUESTS = 429

        /** analysis/03 1.3: the old app's values for a video without category or language (Gaming, German). */
        const val DEFAULT_CATEGORY = "20"
        const val DEFAULT_LANGUAGE = "de-de"

        /** analysis/03 1.3: the video types YouTube takes; mkv and webm were application/octet-stream before (deliberate difference). */
        val MEDIA_TYPES = mapOf(
            "mp4" to "video/mp4", "m4v" to "video/x-m4v", "mov" to "video/quicktime", "avi" to "video/x-msvideo",
            "wmv" to "video/x-ms-wmv", "flv" to "video/x-flv", "mkv" to "video/x-matroska", "webm" to "video/webm",
            "mpg" to "video/mpeg", "mpeg" to "video/mpeg", "3gp" to "video/3gpp", "ts" to "video/mp2t",
        )

        /** DEC C2: only an https address of YouTube's upload on a Google API host gets the token. */
        fun isYouTubeUploadAddress(handle: String): Boolean {
            val address = runCatching { URI(handle) }.getOrNull() ?: return false
            val host = address.host ?: return false
            return address.scheme == "https" && address.rawUserInfo == null && address.port in setOf(-1, 443) &&
                (host == "googleapis.com" || host.endsWith(".googleapis.com")) && address.rawPath == "/upload/youtube/v3/videos"
        }

        fun mediaTypeOf(file: Path): String =
            MEDIA_TYPES[file.fileName.toString().substringAfterLast('.', "").lowercase()] ?: "application/octet-stream"

        /** analysis/03 1.3: the file name without the characters outside ASCII. */
        fun slugOf(file: Path): String = file.fileName.toString().filter { it.code < 128 }

        fun videoOf(details: VideoDetails): Video = Video()
            .setSnippet(
                VideoSnippet()
                    .setTitle(details.title)
                    .setDescription(details.description)
                    .setTags(details.tags)
                    .setCategoryId(details.category ?: DEFAULT_CATEGORY)
                    .setDefaultLanguage(details.language ?: DEFAULT_LANGUAGE)
                    .setDefaultAudioLanguage(details.language ?: DEFAULT_LANGUAGE),
            )
            .setStatus(
                VideoStatus()
                    .setPrivacyStatus(details.privacy?.let(::privacyOf))
                    .setLicense(details.license?.let(::licenseOf))
                    .setEmbeddable(details.embeddable)
                    .setPublicStatsViewable(details.publicStats)
                    .setPublishAt(details.publishAt?.let { DateTime(false, it.toEpochMilli(), 0) })
                    .setSelfDeclaredMadeForKids(details.madeForKids),
            )

        /** DEC Q103: the sizes YouTube takes for a thumbnail (thumbnails.set: at least 4 bytes, at most 50 MiB). */
        val THUMBNAIL_SIZES = 4L..50L * 1024 * 1024

        /** DEC Q103: the image types YouTube takes for a thumbnail, by the bytes they start with. */
        val IMAGE_TYPES = mapOf(
            "image/png" to byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            "image/jpeg" to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        )

        fun imageTypeOf(bytes: ByteArray): String? =
            IMAGE_TYPES.entries.firstOrNull { (_, start) -> bytes.size >= start.size && start.indices.all { bytes[it] == start[it] } }?.key

        /** Puts [field] of [from] over [to]. */
        fun copy(field: DetailField, from: Video, to: Video) {
            val (snippet, status) = to.snippet to to.status
            when (field) {
                DetailField.TITLE -> snippet.title = from.snippet.title
                DetailField.DESCRIPTION -> snippet.description = from.snippet.description
                DetailField.TAGS -> snippet.tags = from.snippet.tags
                DetailField.CATEGORY -> snippet.categoryId = from.snippet.categoryId
                DetailField.LANGUAGE -> {
                    snippet.defaultLanguage = from.snippet.defaultLanguage
                    snippet.defaultAudioLanguage = from.snippet.defaultAudioLanguage
                }
                DetailField.LICENSE -> status.license = from.status.license
                DetailField.PRIVACY -> status.privacyStatus = from.status.privacyStatus
                DetailField.PUBLISH_AT -> status.publishAt = from.status.publishAt
                DetailField.EMBEDDABLE -> status.embeddable = from.status.embeddable
                DetailField.PUBLIC_STATS -> status.publicStatsViewable = from.status.publicStatsViewable
                DetailField.MADE_FOR_KIDS -> status.selfDeclaredMadeForKids = from.status.selfDeclaredMadeForKids
            }
        }

        fun privacyOf(privacy: Privacy) = when (privacy) {
            Privacy.PUBLIC -> "public"
            Privacy.UNLISTED -> "unlisted"
            Privacy.PRIVATE -> "private"
        }

        fun licenseOf(license: License) = when (license) {
            License.YOUTUBE -> "youtube"
            License.CREATIVE_COMMONS -> "creativeCommon"
        }
    }
}
