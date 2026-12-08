package ink.stroh.stfuok.core.domain

import java.time.Duration

/**
 * Global AutoUploader settings (spec/07 readiness check, DEC Q30a): how long
 * size and modification time must stay unchanged, and which temporary or
 * partial files to ignore (filter syntax). Stored and edited later.
 */
data class AutoUploaderSettings(
    val stabilityPeriod: Duration = Duration.ofSeconds(5),
    val ignoredFiles: String = "*.part;*.tmp;*.crdownload",
) {
    init {
        require(stabilityPeriod >= MIN_STABILITY_PERIOD) { "stability period below $MIN_STABILITY_PERIOD: $stabilityPeriod" }
    }

    companion object {
        val MIN_STABILITY_PERIOD: Duration = Duration.ofSeconds(1)
    }
}
