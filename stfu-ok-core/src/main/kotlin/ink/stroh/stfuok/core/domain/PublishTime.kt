package ink.stroh.stfuok.core.domain

import java.time.DayOfWeek
import java.time.LocalTime

/** One publish slot of a template (analysis/06 2.1); a template keeps them as an ordered list. */
data class PublishTime(val dayOfWeek: DayOfWeek, val time: LocalTime, val skipDays: Int)
