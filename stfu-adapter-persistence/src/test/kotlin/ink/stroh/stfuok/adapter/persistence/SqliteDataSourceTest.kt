package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** spec/11: SQLite in WAL mode with foreign keys and a busy timeout on every connection of a small pool. */
class SqliteDataSourceTest {

    @TempDir
    lateinit var directory: Path

    private fun Connection.pragma(name: String): String =
        createStatement().use { statement -> statement.executeQuery("PRAGMA $name").use { it.next(); it.getString(1) } }

    @Test
    fun everyConnectionEnforcesForeignKeysUsesWalAndWaitsForTheWriter() {
        val file = directory.resolve("data/stfu-ok/stfu.db")

        val settings = SqliteDataSource.create(file).use { dataSource ->
            val connections = List(3) { dataSource.connection }
            val values = connections.map { connection -> listOf("foreign_keys", "journal_mode", "busy_timeout").map { connection.pragma(it) } }
            connections.forEach(Connection::close)
            values to dataSource.maximumPoolSize
        }

        assertEquals(List(3) { listOf("1", "wal", "5000") } to 4, settings)
        assertTrue(Files.isRegularFile(file))
    }
}
