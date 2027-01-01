package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.SqliteDataSource
import ink.stroh.stfuok.jdbc.BackupBeforeMigration
import javax.sql.DataSource
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** spec/11 "data safety", DEC Q72. */


class BackupBeforeMigrationTest {

    @TempDir
    lateinit var directory: Path

    private val clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)
    private val backups by lazy { directory.resolve("backups") }
    private val backup by lazy { BackupBeforeMigration(backups, clock) }

    /** The newest real schema version; the test-only migration comes after it. */
    private val current = "16"

    private fun toTestVersion(dataSource: DataSource) =
        Flyway.configure().dataSource(dataSource).locations(TestDatabase.SQLITE_LOCATION, "classpath:db/migration/test-next").load()

    /** The version of the last applied migration; the version column is text, so MAX would compare "2" > "1000". */
    private fun schemaVersion(jdbc: JdbcClient) =
        jdbc.sql("SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank DESC LIMIT 1").query(String::class.java).list().first()

    @Test
    fun aNonEmptyDatabaseIsCopiedBeforeItIsMigrated() {
        TestDatabase.migrated(directory).use { dataSource ->
            JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES ('locale', 'de')").update()

            backup.migrate(toTestVersion(dataSource))

            assertEquals("1000", schemaVersion(JdbcClient.create(dataSource)))
        }
        val copy = backups.resolve("stfu-ok-20260101T100000Z-v$current.db")
        assertTrue(copy.exists(), "no backup at $copy")
        SqliteDataSource.create(copy).use { old ->
            val jdbc = JdbcClient.create(old)
            assertEquals(current, schemaVersion(jdbc))
            assertEquals("de", jdbc.sql("SELECT setting_value FROM app_setting").query(String::class.java).single())
        }
    }


    /** An empty database has nothing to save, and a database without pending migrations is not copied. */
    @Test
    fun anEmptyOrCurrentDatabaseIsNotCopied() {
        SqliteDataSource.create(directory.resolve("stfu-ok.db")).use { dataSource ->
            backup.migrate(Flyway.configure().dataSource(dataSource).locations(TestDatabase.SQLITE_LOCATION).load())
            backup.migrate(Flyway.configure().dataSource(dataSource).locations(TestDatabase.SQLITE_LOCATION).load())

            assertEquals(current, schemaVersion(JdbcClient.create(dataSource)))
        }
        assertEquals(false, backups.exists())
    }


    /** DEC Q72: only the newest ten copies are kept; other files in the folder stay. */
    @Test
    fun onlyTheNewestTenCopiesAreKept() {
        Files.createDirectories(backups)
        val older = (1..10).map { day -> Files.createFile(backups.resolve("stfu-ok-202512%02dT100000Z-v$current.db".format(day))) }
        Files.createFile(backups.resolve("notes.txt"))

        TestDatabase.migrated(directory).use { dataSource -> backup.migrate(toTestVersion(dataSource)) }

        val names = Files.list(backups).use { files -> files.map { it.fileName.toString() }.sorted().toList() }
        assertEquals((older.drop(1).map { it.fileName.toString() } + "notes.txt" + "stfu-ok-20260101T100000Z-v$current.db").sorted(), names)
    }
}
