package ink.stroh.stfuok.adapter.persistence

import java.time.Duration

/** The stored values of one settings group (DEC Q77), read as typed values; a missing key gives the default. */
internal class SettingValues(private val values: Map<String, String>) {

    fun boolean(key: String, default: Boolean): Boolean = values[key]?.toBooleanStrict() ?: default

    fun text(key: String, default: String): String = values[key] ?: default

    /** An empty text stands for "none". */
    fun optionalText(key: String, default: String?): String? = when (val stored = values[key]) {
        null -> default
        else -> stored.ifEmpty { null }
    }

    fun int(key: String, default: Int): Int = values[key]?.toInt() ?: default

    fun optionalInt(key: String, default: Int?): Int? = when (val stored = values[key]) {
        null -> default
        "" -> null
        else -> stored.toInt()
    }

    fun duration(key: String, default: Duration): Duration = values[key]?.let(Duration::parse) ?: default

    fun optionalDuration(key: String, default: Duration?): Duration? = when (val stored = values[key]) {
        null -> default
        "" -> null
        else -> Duration.parse(stored)
    }
}
