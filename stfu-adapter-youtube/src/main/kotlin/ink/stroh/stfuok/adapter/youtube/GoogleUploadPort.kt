package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.googleapis.media.MediaHttpUploader
import com.google.api.client.http.InputStreamContent
import com.google.api.client.util.DateTime
import com.google.api.services.youtube.model.Video
import com.google.api.services.youtube.model.VideoSnippet
import com.google.api.services.youtube.model.VideoStatus
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import java.nio.file.Files
import java.nio.file.Path

/**
 * The upload port on YouTube (spec/05, analysis/03 1.3, analysis/04): the video step is a resumable videos.insert
 * with every field and option the old app sent. Each step runs on its own background thread.
 */
class GoogleUploadPort(
    private val google: GoogleAuthorization,
    /** The bytes sent per request, rounded down to steps of 256 KiB, at least one; each confirmed chunk is progress. */
    chunkSize: Int = MediaHttpUploader.DEFAULT_CHUNK_SIZE,
    private val runInBackground: (Runnable) -> Unit = { Thread.ofVirtual().name("youtube-upload").start(it) },
    private val log: System.Logger = System.getLogger(GoogleUploadPort::class.java.name),
) : UploadPort {

    private val chunkSize = maxOf(chunkSize / STEP * STEP, STEP)

    override fun start(request: StepRequest, listener: StepListener): RunningStep {
        runInBackground {
            val outcome = upload(request, listener)
            if (outcome !is StepOutcome.Succeeded) log.log(System.Logger.Level.WARNING, "The YouTube step {0} did not succeed: {1}", request.step, outcome)
            listener.finished(outcome)
        }
        return object : RunningStep {
            override fun cancel() = Unit

            override fun changeBandwidthLimit(bytesPerSecond: Long?) = Unit
        }
    }

    private fun upload(request: StepRequest, listener: StepListener): StepOutcome {
        val call = try {
            insert(request, listener)
        } catch (e: GoogleJsonResponseException) {
            return outcomeOf(e)
        }
        return when (call) {
            is GoogleCall.Done -> StepOutcome.Succeeded(call.value)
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
            else -> throw e
        }
    }

    /** Status, reason and YouTube's message; never the request, which holds the upload address. */
    private fun textOf(e: GoogleJsonResponseException) = "${e.statusCode} ${e.details?.errors?.firstOrNull()?.reason}: ${e.details?.message}"

    private fun insert(request: StepRequest, listener: StepListener): GoogleCall<String> {
        val file = Path.of(request.videoFile)
        val details = request.details
        return google.withYouTube(request.accountId) { youTube ->
            Files.newInputStream(file).use { stream ->
                val content = InputStreamContent(mediaTypeOf(file), stream).setLength(Files.size(file))
                val insert = youTube.videos().insert(PARTS, videoOf(details), content)
                    .setNotifySubscribers(details.notifySubscribers)
                    .setAutoLevels(details.autoLevels)
                    .setStabilize(details.stabilize)
                insert.requestHeaders.set("Slug", slugOf(file))
                insert.mediaHttpUploader.setChunkSize(chunkSize).setProgressListener { uploader ->
                    if (uploader.uploadState in CONFIRMED) listener.progress(UploadProgress(uploader.numBytesUploaded))
                }
                insert.execute().id
            }
        }
    }

    private companion object {
        /** analysis/03 1.3: contentDetails is asked for although nothing of it is sent. */
        val PARTS = listOf("snippet", "status", "contentDetails")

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
