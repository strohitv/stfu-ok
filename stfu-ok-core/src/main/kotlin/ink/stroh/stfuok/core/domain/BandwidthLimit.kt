package ink.stroh.stfuok.core.domain

/**
 * The upload speed limit (ADD 5, analysis/04 1.6, DEC Q35, Q36): a switch, off by default, and the limit in bytes
 * per second, 1,000,000 by default. Kept in memory only, like in the old app.
 */
data class BandwidthLimit(val enabled: Boolean = false, val bytesPerSecond: Long = 1_000_000)
