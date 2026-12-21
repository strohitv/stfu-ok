package ink.stroh.stfuok.playlistservice.testkit

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A clock that tests move forward explicitly. */
class MutableClock(private var now: Instant = Instant.parse("2026-01-01T10:00:00Z"), private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    fun advance(duration: Duration) {
        now = now.plus(duration)
    }

    override fun instant(): Instant = now
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)
}
