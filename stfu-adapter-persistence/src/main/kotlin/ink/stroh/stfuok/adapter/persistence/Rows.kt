package ink.stroh.stfuok.adapter.persistence

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.KeyHolder
import java.time.Instant
import java.time.temporal.ChronoUnit

/** The id the database generated for the row just inserted. */
internal fun KeyHolder.generatedId(): Long = requireNotNull(keys?.get("id") ?: key) { "no generated id" }.let { (it as Number).toLong() }

/** An enum stored by name (DEC Q69). */
internal inline fun <reified E : Enum<E>> enumOf(name: String): E =
    enumValues<E>().firstOrNull { it.name == name } ?: error("Unknown ${E::class.simpleName} value '$name' in the database")

/**
 * Which of [videoFiles] are stored in [table], compared exactly or ignoring case. Ignoring case uses the lowercase
 * key column written by Kotlin, because SQL's LOWER() handles only ASCII in SQLite (umlauts).
 */
internal fun storedVideoFiles(jdbc: JdbcClient, table: String, videoFiles: Collection<String>, caseSensitive: Boolean): Set<String> {
    val column = if (caseSensitive) "video_file" else "video_file_key"
    fun key(file: String) = if (caseSensitive) file else file.lowercase()
    val found = videoFiles.map(::key).distinct().chunked(500).flatMap { chunk ->
        jdbc.sql("SELECT DISTINCT $column FROM $table WHERE $column IN (:files)").param("files", chunk).query { rs, _ -> rs.getString(1) }.list()
    }.toSet()
    return videoFiles.filter { key(it) in found }.toSet()
}

/** An instant as it comes back from the database, which keeps milliseconds (DEC Q68). */
internal fun Instant.storedPrecision(): Instant = truncatedTo(ChronoUnit.MILLIS)
