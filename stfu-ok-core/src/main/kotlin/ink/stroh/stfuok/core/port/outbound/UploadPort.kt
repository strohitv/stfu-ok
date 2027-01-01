package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails

/**
 * Outbound port: runs one step of an upload job for one account (spec/05,
 * DEC Q33d). Asynchronous: the adapter reports progress and the outcome on
 * the core's executor (DEC Q31h). Its contract test comes with the YouTube adapter.
 */
interface UploadPort {
    fun start(request: StepRequest, listener: StepListener): RunningStep
}

/** [videoId] is null only for the video step, which creates it. */
data class StepRequest(
    val accountId: AccountId,
    val step: UploadStep,
    val videoFile: String,
    val videoId: String?,
    val details: VideoDetails,
    /** The video step continues the session of this handle (spec/05, DEC Q34a); never shown in text. */
    val resumeHandle: String? = null,
    /** At most this many bytes per second for the video and thumbnail upload; null for no limit (DEC Q35, Q37). */
    val bandwidthLimit: Long? = null,
    /** The details step sends only these fields of [details] (SC17). */
    val changedDetails: Set<DetailField> = emptySet(),
) {
    override fun toString() =
        "StepRequest(accountId=$accountId, step=$step, videoFile=$videoFile, videoId=$videoId, details=$details, bandwidthLimit=$bandwidthLimit, changedDetails=$changedDetails)"
}

interface StepListener {
    fun progress(progress: UploadProgress)

    fun finished(outcome: StepOutcome)
}

/**
 * The server confirmed [confirmedBytes] of the file so far. The video step also reports the opaque
 * [resumeHandle] that continues its session (spec/05, DEC Q34a); the core never looks inside it.
 */
/**
 * [confirmedBytes] YouTube has confirmed (with the [resumeHandle] to resume from there); [sentBytes] were sent so far,
 * confirmed or not, and are only shown (DEC Q251).
 */
data class UploadProgress(val confirmedBytes: Long, val resumeHandle: String? = null, val sentBytes: Long = confirmedBytes) {
    /** Never shows the handle (spec/05). */
    override fun toString() = "UploadProgress(confirmedBytes=$confirmedBytes, sentBytes=$sentBytes)"
}

sealed interface StepOutcome {
    /** [videoId] is set by the video step. */
    data class Succeeded(val videoId: String? = null) : StepOutcome

    /** A failure worth retrying; [reason] is for the log. */
    data class Failed(val reason: String) : StepOutcome

    data object QuotaExceeded : StepOutcome

    /** YouTube rejected the request itself (an invalid field, for example); retrying it would fail again (DEC B4). */
    data class Rejected(val reason: String) : StepOutcome

    data class AuthorizationFailed(val reason: String) : StepOutcome

    /** The server no longer knows or rejects the resume handle; the upload must start over (spec/05, DEC Q34a). */
    data object SessionExpired : StepOutcome
}

/** A step that runs; cancelling stops it without an outcome. */
interface RunningStep {
    fun cancel()

    /** Applies a new limit at once, in bytes per second; null for no limit (DEC Q38). */
    fun changeBandwidthLimit(bytesPerSecond: Long?)
}
