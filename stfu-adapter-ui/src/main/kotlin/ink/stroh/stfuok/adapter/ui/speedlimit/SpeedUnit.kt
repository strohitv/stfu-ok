package ink.stroh.stfuok.adapter.ui.speedlimit

/** The units of the speed limit row (DEC Q35, S3), decimal like the old app: factor 1000 per unit. */
enum class SpeedUnit(private val factor: Long) {
    KILO(1_000L),
    MEGA(1_000_000L),
    GIGA(1_000_000_000L),
    TERA(1_000_000_000_000L),
    ;

    fun bytesPerSecond(number: Int): Long = number * factor
}
