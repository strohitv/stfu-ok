package ink.stroh.stfuok.adapter.persistence

import java.time.Duration
import java.time.format.DateTimeParseException

/**
 * The stored values of the settings group [prefix] (DEC Q77), read as typed values. A missing key gives the default;
 * so does a value that cannot be read or is not [valid], with a warning naming the key (DEC Q78).
 */
internal class SettingValues(private val prefix: String, private val values: Map<String, String>, private val log: System.Logger) {

    fun boolean(key: String, default: Boolean): Boolean = read(key, default) { it.toBooleanStrict() }

    fun text(key: String, default: String): String = values[key] ?: default

    /** An empty text stands for "none". */
    fun optionalText(key: String, default: String?): String? = read(key, default) { it.ifEmpty { null } }

    fun int(key: String, default: Int, valid: (Int) -> Boolean = { true }): Int = read(key, default) { it.toInt().also { check(valid(it)) } }

    fun optionalInt(key: String, default: Int?, valid: (Int) -> Boolean = { true }): Int? =
        read(key, default) { it.ifEmpty { null }?.toInt()?.also { check(valid(it)) } }

    fun duration(key: String, default: Duration, valid: (Duration) -> Boolean = { true }): Duration =
        read(key, default) { Duration.parse(it).also { check(valid(it)) } }

    fun optionalDuration(key: String, default: Duration?, valid: (Duration) -> Boolean = { true }): Duration? =
        read(key, default) { it.ifEmpty { null }?.let(Duration::parse)?.also { check(valid(it)) } }

    private fun <T> read(key: String, default: T, parse: (String) -> T): T {
        val stored = values[key] ?: return default
        return try {
            parse(stored)
        } catch (_: IllegalArgumentException) {
            invalid(key, default)
        } catch (_: IllegalStateException) {
            invalid(key, default)
        } catch (_: DateTimeParseException) {
            invalid(key, default)
        }
    }

    private fun <T> invalid(key: String, default: T): T {
        log.log(System.Logger.Level.WARNING, "Invalid stored setting {0}.{1}; using its default", prefix, key)
        return default
    }
}
