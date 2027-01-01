package ink.stroh.stfuok.core.domain

import java.time.Duration

/**
 * Global AutoUploader settings (spec/07 readiness check, DEC Q30a): how long
 * size and modification time must stay unchanged, and which temporary or
 * partial files to ignore (filter syntax), and how often directories
 * without native watching are scanned and natively watched ones rescanned
 * (null: no safety rescan) (DEC Q31b). Stored and edited later.
 */
data class AutoUploaderSettings(
    val stabilityPeriod: Duration = Duration.ofSeconds(5),
    val ignoredFiles: String = "*.part;*.tmp;*.crdownload",
    val pollingInterval: Duration = Duration.ofSeconds(10),
    val safetyRescanInterval: Duration? = Duration.ofMinutes(10),
    /** After this many safety rescan misses within [missWindow] a directory is polled (DEC Q16, Q31b). */
    val missesForPolling: Int = 3,
    val missWindow: Duration = Duration.ofHours(1),
) {
    init {
        require(stabilityPeriod >= MIN_STABILITY_PERIOD) { "stability period below $MIN_STABILITY_PERIOD: $stabilityPeriod" }
        require(pollingInterval >= MIN_POLLING_INTERVAL) { "polling interval below $MIN_POLLING_INTERVAL: $pollingInterval" }
        require(safetyRescanInterval == null || safetyRescanInterval >= MIN_SAFETY_RESCAN_INTERVAL) {
            "safety rescan interval below $MIN_SAFETY_RESCAN_INTERVAL: $safetyRescanInterval"
        }
    }

    companion object {
        val MIN_STABILITY_PERIOD: Duration = Duration.ofSeconds(1)
        val MIN_POLLING_INTERVAL: Duration = Duration.ofSeconds(2)
        val MIN_SAFETY_RESCAN_INTERVAL: Duration = Duration.ofMinutes(1)
    }
}
