package ink.stroh.stfuok.core.domain

import java.time.Duration

/**
 * Global AutoUploader settings (spec/07 readiness check, DEC Q30a): how long
 * size and modification time must stay unchanged, and which temporary or
 * partial files to ignore (filter syntax), and how often directories
 * without native watching are scanned (DEC Q31b). Stored and edited later.
 */
data class AutoUploaderSettings(
    val stabilityPeriod: Duration = Duration.ofSeconds(5),
    val ignoredFiles: String = "*.part;*.tmp;*.crdownload",
    val pollingInterval: Duration = Duration.ofSeconds(10),
) {
    init {
        require(stabilityPeriod >= MIN_STABILITY_PERIOD) { "stability period below $MIN_STABILITY_PERIOD: $stabilityPeriod" }
        require(pollingInterval >= MIN_POLLING_INTERVAL) { "polling interval below $MIN_POLLING_INTERVAL: $pollingInterval" }
    }

    companion object {
        val MIN_STABILITY_PERIOD: Duration = Duration.ofSeconds(1)
        val MIN_POLLING_INTERVAL: Duration = Duration.ofSeconds(2)
    }
}
