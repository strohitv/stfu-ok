package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertTrue

/** The migration contract on SQLite; the file is opened as the service opens it. */
class SqliteServiceMigrationTest : ServiceMigrationContract() {

    @TempDir
    lateinit var folder: Path

    override fun migratedDatabase(): HikariDataSource = ServiceTestDatabase.migrated(folder)

    override fun tableNames(jdbc: JdbcClient): List<String?> =
        jdbc.sql("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
            .query(String::class.java).list()

    @Test
    fun theServiceOpensItsSqliteFileInTheFolderAndNeverAnInMemoryDatabase() {
        val settings = ServiceDatabaseSettings.from({ null }, folder.resolve("instance"))

        ServiceDataSource.open(settings, emptyMap()).use { dataSource ->
            assertTrue(dataSource.jdbcUrl.endsWith("playlistservice.db"), dataSource.jdbcUrl)
        }
        assertTrue(Files.isRegularFile(folder.resolve("instance/playlistservice.db")))
    }
}
