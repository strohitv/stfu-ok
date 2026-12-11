package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.googleapis.media.MediaHttpUploader
import com.google.api.client.http.HttpBackOffIOExceptionHandler
import com.google.api.client.http.HttpBackOffUnsuccessfulResponseHandler
import com.google.api.client.http.HttpRequest
import com.google.api.client.http.InputStreamContent
import com.google.api.client.util.DateTime
import com.google.api.client.util.ExponentialBackOff
import com.google.api.client.util.NanoClock
import com.google.api.client.util.Sleeper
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
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import kotlin.math.ceil
import java.nio.file.Path
import java.util.concurrent.Executor

/**
 * The upload port on YouTube (spec/05, analysis/03 1.3, analysis/04): the video step is a resumable videos.insert
 * with every field and option the old app sent; the details step changes only the edited fields (SC17). Each step
 * runs on its own background thread. The thumbnail and playlist steps come with E6; until then they end as Rejected.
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

        fun progress(progress: UploadProgress) = tell { listener.progress(progress) }

        fun finished(outcome: StepOutcome) = tell { listener.finished(outcome) }

        /** On the core's executor, and only if the step is still not cancelled when it gets there. */
        private fun tell(callback: () -> Unit) {
            if (!cancelled) callbacks.execute { if (!cancelled) callback() }
        }

        fun read(file: Path): InputStream {
            left = Files.size(file)
            return object : FilterInputStream(Files.newInputStream(file)) {
                override fun read(): Int = checked { super.read() }

                override fun read(b: ByteArray, off: Int, len: Int): Int = checked {
                    val allowed = allow(len)
                    super.read(b, off, allowed.bytes).also { read -> count(allowed, read) }
                }

                private fun checked(read: () -> Int): Int = if (cancelled) throw IOException("the upload was cancelled") else read()
            }
        }

        /** The bytes counted against the limit since [windowStart] (nanoseconds of [clock]); the bytes of the file left. */
        private var windowStart = clock.nanoTime()
        private var windowBytes = 0L
        private var left = 0L

        /** A read of at most [bytes]; [counted] when they were counted against the limit before the read. */
        private class Allowance(val bytes: Int, val counted: Boolean)

        /** Waits until the next read is within the limit: at most one second's worth and no more than the file has left. */
        private fun allow(wanted: Int): Allowance {
            val (allowance, wait) = next(wanted)
            if (wait > 0) sleeper.sleep(wait)
            return allowance
        }

        /** The next read and the milliseconds to wait before it; the wait happens outside the lock. */
        @Synchronized
        private fun next(wanted: Int): Pair<Allowance, Long> {
            val limit = limit
            if (limit == null || left <= 0) return Allowance(wanted, counted = false) to 0L
            val bytes = minOf(wanted.toLong(), limit, left).toInt()
            windowBytes += bytes
            val due = windowStart + windowBytes * 1_000_000_000.0 / limit
            return Allowance(bytes, counted = true) to ceil((due - clock.nanoTime()) / 1_000_000.0).toLong()
        }

        /** A short read gives back what it did not take. */
        @Synchronized
        private fun count(allowance: Allowance, read: Int) {
            val got = maxOf(read, 0)
            left -= got
            if (allowance.counted) windowBytes = maxOf(windowBytes - (allowance.bytes - got), 0)
        }
    }

    private fun upload(request: StepRequest, step: Step): StepOutcome {
        val call = try {
            when (request.step) {
                UploadStep.VIDEO -> insert(request, step)
                UploadStep.DETAILS -> changeDetails(request, step)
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

    /** analysis/03 1.4, DEC B2: quota and the channel's upload limit wait for the reset. */
    private fun outcomeOf(e: GoogleJsonResponseException): StepOutcome {
        val reason = e.details?.errors?.firstOrNull()?.reason
        return when {
            e.statusCode == 403 && reason in QUOTA_REASONS -> StepOutcome.QuotaExceeded
            e.statusCode == 401 -> StepOutcome.AuthorizationFailed(textOf(e))
            e.statusCode in 400..499 -> StepOutcome.Rejected(textOf(e))
            else -> StepOutcome.Failed(textOf(e))
        }
    }

    /**
     * Server errors and network failures are retried in the same request after waits that double from 1 s to at
     * most 32 s, for at most 2 minutes. A 401 is still the credential's, which refreshes the token. A cancelled
     * [step] is not retried.
     */
    private fun retryWithin(request: HttpRequest, step: Step) {
        val backOff = ExponentialBackOff.Builder()
            .setInitialIntervalMillis(1_000)
            .setMultiplier(2.0)
            .setMaxIntervalMillis(32_000)
            .setMaxElapsedTimeMillis(120_000)
            .setRandomizationFactor(jitter)
            .setNanoClock(clock)
            .build()
        val credential = request.unsuccessfulResponseHandler
        val serverErrors = HttpBackOffUnsuccessfulResponseHandler(backOff).setSleeper(sleeper)
        request.setUnsuccessfulResponseHandler { sent, response, retry ->
            credential?.handleResponse(sent, response, retry) == true || serverErrors.handleResponse(sent, response, retry)
        }
        val networkFailures = HttpBackOffIOExceptionHandler(backOff).setSleeper(sleeper)
        request.setIOExceptionHandler { sent, retry -> !step.cancelled && networkFailures.handleIOException(sent, retry) }
    }

    /** Status, reason and YouTube's message; never the request, which holds the upload address. */
    private fun textOf(e: GoogleJsonResponseException) = "${e.statusCode} ${e.details?.errors?.firstOrNull()?.reason}: ${e.details?.message}"

    private fun insert(request: StepRequest, step: Step): GoogleCall<StepOutcome> {
        val file = Path.of(request.videoFile)
        val details = request.details
        return google.withYouTube(request.accountId, { retryWithin(it, step) }) { youTube ->
            step.read(file).use { stream ->
                val content = InputStreamContent(mediaTypeOf(file), stream).setLength(Files.size(file))
                val insert = youTube.videos().insert(PARTS, videoOf(details), content)
                    .setNotifySubscribers(details.notifySubscribers)
                    .setAutoLevels(details.autoLevels)
                    .setStabilize(details.stabilize)
                insert.requestHeaders.set("Slug", slugOf(file))
                insert.mediaHttpUploader.setChunkSize(chunkSize).setProgressListener { uploader ->
                    if (uploader.uploadState in CONFIRMED) step.progress(UploadProgress(uploader.numBytesUploaded))
                }
                StepOutcome.Succeeded(insert.execute().id)
            }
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

    private companion object {
        /** analysis/03 1.3: contentDetails is asked for although nothing of it is sent. */
        val PARTS = listOf("snippet", "status", "contentDetails")

        /** analysis/03 Y11: the parts the details step reads and changes. */
        val DETAIL_PARTS = listOf("snippet", "status")

        const val STEP = MediaHttpUploader.MINIMUM_CHUNK_SIZE

        val QUOTA_REASONS = setOf("quotaExceeded", "dailyLimitExceeded", "uploadLimitExceeded")

        /** The states after YouTube confirmed a chunk. */
        val CONFIRMED = setOf(MediaHttpUploader.UploadState.MEDIA_IN_PROGRESS, MediaHttpUploader.UploadState.MEDIA_COMPLETE)

        /** analysis/03 1.3: the old app's values for a video without category or language (Gaming, German). */
        const val DEFAULT_CATEGORY = "20"
        const val DEFAULT_LANGUAGE = "de-de"

        /** analysis/03 1.3: the video types YouTube takes; mkv and webm were application/octet-stream before (deliberate difference). */
        val MEDIA_TYPES = mapOf(
            "mp4" to "video/mp4", "m4v" to "video/x-m4v", "mov" to "video/quicktime", "avi" to "video/x-msvideo",
            "wmv" to "video/x-ms-wmv", "flv" to "video/x-flv", "mkv" to "video/x-matroska", "webm" to "video/webm",
            "mpg" to "video/mpeg", "mpeg" to "video/mpeg", "3gp" to "video/3gpp", "ts" to "video/mp2t",
        )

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
