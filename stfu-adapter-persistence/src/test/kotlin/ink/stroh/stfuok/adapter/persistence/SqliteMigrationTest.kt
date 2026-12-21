package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.SqliteDataSource
import com.zaxxer.hikari.HikariDataSource
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path

class SqliteMigrationTest : MigrationContract() {

    @TempDir
    lateinit var directory: Path

    override fun migratedDatabase(): HikariDataSource = TestDatabase.migrated(directory)

    override fun emptyDatabase(): HikariDataSource = SqliteDataSource.create(directory.resolve("old.db"))

    override val location = TestDatabase.SQLITE_LOCATION

    override fun tableNames(jdbc: JdbcClient): List<String?> =
        jdbc.sql("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
            .query(String::class.java).list()
}
