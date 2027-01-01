package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.PublishTimeCalculator
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime

/**
 * The publish times of one directory in one run, in the zone of [clock] (ADD 2, DEC Q42a): now comes from the
 * injected clock; a nonexistent local time moves later by the gap, a doubled one takes the earlier offset (Q42b).
 */
class PublishSchedule(times: List<PublishTime>, start: LocalDateTime, startIndex: Int?, private val clock: Clock) {
    private val calculator = PublishTimeCalculator(times, start, startIndex)

    /** The publish time of the next video. */
    fun next(): Instant = calculator.next(LocalDateTime.now(clock)).atZone(clock.zone).toInstant()

    /** The next upload suggestion after the videos so far, as a local time. */
    fun suggestion(): LocalDateTime = calculator.preview(LocalDateTime.now(clock))
}
