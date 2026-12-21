package ink.stroh.stfuok.playlistservice.adapter.persistence

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import javax.sql.DataSource
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS3 P7, like DEC Q72: a copy of a non-empty SQLite file in backups/ before it is migrated; the newest ten stay. */
class ServiceBackupBeforeMigrationTest {

    @TempDir
    lateinit var folder: Path

    private val clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)
    private val backups by lazy { folder.resolve("backups") }
    private val sqlite = ServiceDatabaseVendor.SQLITE

    private fun toTestVersion(dataSource: DataSource) =
        Flyway.configure().dataSource(dataSource).locations(ServiceMigrations.location(sqlite), "classpath:db/playlistservice/test-next").load()

    private fun current(dataSource: DataSource) = ServiceMigrations.flyway(dataSource, sqlite)

    private fun schemaVersion(jdbc: JdbcClient) =
        jdbc.sql("SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank DESC LIMIT 1").query(String::class.java).single()

    @Test
    fun aNonEmptyDatabaseIsCopiedBeforeItIsMigrated() {
        ServiceTestDatabase.migrated(folder).use { dataSource ->
            JdbcClient.create(dataSource).sql("INSERT INTO channel (title, youtube_channel_id, needs_sign_in) VALUES ('Strohi', 'UC-1', FALSE)").update()

            ServiceMigrations.migrate(toTestVersion(dataSource), sqlite, folder, clock)

            assertEquals("1000", schemaVersion(JdbcClient.create(dataSource)))
        }
        val copy = backups.resolve("playlistservice-20260101T100000Z-v1.db")
        assertTrue(copy.exists(), "no backup at $copy")
        ServiceDataSource.sqlite(copy).use { old ->
            val jdbc = JdbcClient.create(old)
            assertEquals("1", schemaVersion(jdbc))
            assertEquals("Strohi", jdbc.sql("SELECT title FROM channel").query(String::class.java).single())
        }
    }

    @Test
    fun anEmptyOrCurrentDatabaseIsNotCopied() {
        ServiceDataSource.sqlite(folder.resolve("playlistservice.db")).use { dataSource ->
            ServiceMigrations.migrate(current(dataSource), sqlite, folder, clock)
            ServiceMigrations.migrate(current(dataSource), sqlite, folder, clock)

            assertEquals("1", schemaVersion(JdbcClient.create(dataSource)))
        }
        assertEquals(false, backups.exists())
    }

    @Test
    fun onlyTheNewestTenCopiesAreKeptAndOtherFilesStay() {
        Files.createDirectories(backups)
        val older = (1..10).map { day -> Files.createFile(backups.resolve("playlistservice-202512%02dT100000Z-v1.db".format(day))) }
        Files.createFile(backups.resolve("notes.txt"))

        ServiceTestDatabase.migrated(folder).use { dataSource -> ServiceMigrations.migrate(toTestVersion(dataSource), sqlite, folder, clock) }

        val names = Files.list(backups).use { files -> files.map { it.fileName.toString() }.sorted().toList() }
        assertEquals((older.drop(1).map { it.fileName.toString() } + "notes.txt" + "playlistservice-20260101T100000Z-v1.db").sorted(), names)
    }
}
