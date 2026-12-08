package ink.stroh.stfuok.core.domain

import java.time.Instant

/**
 * What the core keeps to resume an interrupted upload (spec/05): the opaque
 * handle of the upload adapter, the bytes the server confirmed, the file
 * fingerprint (size and modification time) and when this was updated.
 * The handle is never shown in text, so it cannot reach a log.
 */
data class ResumeData(
    val resumeHandle: String,
    val confirmedBytes: Long,
    val fileSize: Long,
    val fileModified: Instant,
    val updatedAt: Instant,
) {
    override fun toString() =
        "ResumeData(confirmedBytes=$confirmedBytes, fileSize=$fileSize, fileModified=$fileModified, updatedAt=$updatedAt)"
}
