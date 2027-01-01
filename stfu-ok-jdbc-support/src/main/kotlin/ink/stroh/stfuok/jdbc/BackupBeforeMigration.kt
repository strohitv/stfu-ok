package ink.stroh.stfuok.jdbc

import org.flywaydb.core.Flyway
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * spec/11 "data safety", DEC Q72: before a migration of a non-empty database a consistent copy (VACUUM INTO) goes
 * to [backups] as <[prefix]>-<UTC time>-v<schema version>.db; the newest [keep] copies are kept.
 */
class BackupBeforeMigration(
    private val backups: Path,
    private val clock: Clock,
    private val prefix: String = "stfu-ok",
    private val keep: Int = 10,
) {

    fun migrate(flyway: Flyway) {
        val info = flyway.info()
        val current = info.current()
        if (current != null && info.pending().isNotEmpty()) copy(flyway, current.version.toString())
        flyway.migrate()
    }

    private fun copy(flyway: Flyway, version: String) {
        Files.createDirectories(backups)
        val target = backups.resolve("$prefix-${STAMP.format(clock.instant())}-v$version.db").toAbsolutePath()
        flyway.configuration.dataSource.connection.use { connection ->
            connection.createStatement().use { it.execute("VACUUM INTO '${target.toString().replace("'", "''")}'") }
        }
        pruneOldCopies()
    }

    /** The UTC stamp in the name sorts by time. */
    private fun pruneOldCopies() {
        val copies = Files.list(backups).use { files ->
            files.filter { it.fileName.toString().let { name -> name.startsWith("$prefix-") && name.endsWith(".db") } }.sorted().toList()
        }
        copies.dropLast(keep).forEach(Files::delete)
    }

    private companion object {
        val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    }
}
