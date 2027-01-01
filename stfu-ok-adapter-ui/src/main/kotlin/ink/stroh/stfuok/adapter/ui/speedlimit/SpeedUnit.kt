package ink.stroh.stfuok.adapter.ui.speedlimit

/** The units of the speed limit row (DEC Q35, S3), decimal like the old app: factor 1000 per unit. */
enum class SpeedUnit(private val factor: Long) {
    KILO(1_000L),
    MEGA(1_000_000L),
    GIGA(1_000_000_000L),
    TERA(1_000_000_000_000L),
    ;

    fun bytesPerSecond(number: Int): Long = number * factor

    /** The limit as a whole number of this unit within the row's range, or null. */
    internal fun wholeNumber(bytesPerSecond: Long): Int? =
        if (bytesPerSecond % factor != 0L) null
        else (bytesPerSecond / factor).takeIf { it in ShownLimit.MIN_NUMBER..ShownLimit.MAX_NUMBER }?.toInt()
}

/** A limit as the row shows it: number and unit (DEC S3). */
data class ShownLimit(val number: Int, val unit: SpeedUnit) {
    companion object {
        /** The range of the number field, as in the old app. */
        const val MIN_NUMBER = 1
        const val MAX_NUMBER = 99_999

        /** The largest unit giving a whole number in the range, else kByte/s rounded up within the range. */
        fun of(bytesPerSecond: Long): ShownLimit =
            SpeedUnit.entries.reversed().firstNotNullOfOrNull { unit -> unit.wholeNumber(bytesPerSecond)?.let { ShownLimit(it, unit) } }
                ?: ShownLimit(roundedUpKilo(bytesPerSecond), SpeedUnit.KILO)

        private fun roundedUpKilo(bytesPerSecond: Long): Int =
            ((bytesPerSecond + 999) / 1000).coerceIn(MIN_NUMBER.toLong(), MAX_NUMBER.toLong()).toInt()
    }
}
