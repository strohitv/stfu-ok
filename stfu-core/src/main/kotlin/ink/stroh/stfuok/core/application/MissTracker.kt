package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.WatchPathId
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Counts the files safety rescans found but no event reported, per directory
 * (spec/07 Diagnostics), and tells when a directory had enough of them within
 * the window to be polled instead (DEC Q16, Q31b).
 */
internal class MissTracker(private val settings: () -> AutoUploaderSettings, private val clock: Clock) {
    private val counts = mutableMapOf<WatchPathId, Int>()
    private val recent = mutableMapOf<WatchPathId, MutableList<Instant>>()

    /** Counts one miss for diagnostics only; it never leads to polling (DEC Q32 b: overflow rescans). */
    fun count(directory: WatchPathId) {
        counts.merge(directory, 1, Int::plus)
    }

    /** Records one miss; true when the directory should switch to polling. */
    fun record(directory: WatchPathId): Boolean {
        count(directory)
        val now = clock.instant()
        val times = recent.getOrPut(directory) { mutableListOf() }
        times += now
        times.removeIf { Duration.between(it, now) >= settings().missWindow }
        return times.size >= settings().missesForPolling
    }

    fun counts(): Map<WatchPathId, Int> = counts.toMap()
}
