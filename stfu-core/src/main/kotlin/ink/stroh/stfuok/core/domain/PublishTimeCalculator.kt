package ink.stroh.stfuok.core.domain

import java.time.LocalDateTime

/**
 * The publish times of the videos of one directory in one run (ADD 2, analysis/06 2.2): each video takes the next
 * entry of [times] in list order, at its next occurrence after the previous video's time plus that entry's skip
 * days. A past start moves forward until the result is not before now. Local times; the zone is the caller's.
 */
class PublishTimeCalculator(
    private val times: List<PublishTime>,
    start: LocalDateTime,
    startIndex: Int? = null,
) {
    private var state = State(last = start, pos = startIndex?.takeIf { it in times.indices } ?: firstSlot(start), first = true)

    /** The publish time of the next video; advances the calculator. */
    fun next(now: LocalDateTime): LocalDateTime {
        val (result, after) = calculate(state, now)
        state = after
        return result
    }

    /** What [next] would give now, without advancing (fixes R-S4). */
    fun preview(now: LocalDateTime): LocalDateTime = calculate(state, now).first

    /** [last] is the previous time plus its skip days, [pos] the next entry, [first] until the first result. */
    private data class State(val last: LocalDateTime, val pos: Int, val first: Boolean)

    /** Moves forward entry by entry until the result is not before [now]; each step reads its own values (fixes R-S1). */
    private fun calculate(from: State, now: LocalDateTime): Pair<LocalDateTime, State> {
        var current = from
        while (true) {
            val slot = times[current.pos]
            var days = Math.floorMod(slot.dayOfWeek.value - current.last.dayOfWeek.value, 7)
            val sameDayIsPast = if (current.first) slot.time < current.last.toLocalTime() else slot.time <= current.last.toLocalTime()
            if (days == 0 && sameDayIsPast) days = 7
            val result = current.last.toLocalDate().plusDays(days.toLong()).atTime(slot.time)
            val last = result.plusDays(slot.skipDays.toLong())
            current = State(last, nextPos(current.pos, result, last), first = false)
            if (!result.isBefore(now)) return result to current
        }
    }

    /** The next entry in list order whose next occurrence after [result] lies after [last]; else simply the next (Q42c). */
    private fun nextPos(pos: Int, result: LocalDateTime, last: LocalDateTime): Int =
        (1..times.size).map { (pos + it) % times.size }.firstOrNull { occurrenceAfter(times[it], result).isAfter(last) }
            ?: ((pos + 1) % times.size)

    /** The entry whose next occurrence from [start] comes first; a slot at exactly [start] counts. */
    private fun firstSlot(start: LocalDateTime): Int =
        times.indices.minBy { i ->
            val slot = times[i]
            val from = if (start.toLocalTime() > slot.time) start.toLocalDate().plusDays(1) else start.toLocalDate()
            from.plusDays(Math.floorMod(slot.dayOfWeek.value - from.dayOfWeek.value, 7).toLong()).atTime(slot.time)
        }

    private fun occurrenceAfter(slot: PublishTime, time: LocalDateTime): LocalDateTime {
        var days = Math.floorMod(slot.dayOfWeek.value - time.dayOfWeek.value, 7)
        if (days == 0 && slot.time <= time.toLocalTime()) days = 7
        return time.toLocalDate().plusDays(days.toLong()).atTime(slot.time)
    }
}
