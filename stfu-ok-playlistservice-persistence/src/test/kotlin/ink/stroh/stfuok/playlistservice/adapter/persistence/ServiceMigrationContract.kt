package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS3 P6, DEC Q290: an empty database migrates to schema V1, the same logical schema on every vendor. */
abstract class ServiceMigrationContract {

    /** An empty database, migrated with the vendor's folder. */
    protected abstract fun migratedDatabase(): HikariDataSource

    /** The names of the tables in the database, sorted. */
    protected abstract fun tableNames(jdbc: JdbcClient): List<String?>

    private val dataSource by lazy { migratedDatabase() }
    private val jdbc by lazy { JdbcClient.create(dataSource) }

    @AfterTest
    fun close() = dataSource.close()

    @Test
    fun anEmptyDatabaseGetsTheTablesOfSchemaVersionOne() {
        assertEquals(listOf("channel", "flyway_schema_history", "task"), tableNames(jdbc))
    }

    @Test
    fun foreignKeysAreEnforced() {
        val refused = runCatching {
            jdbc.sql(
                """
                INSERT INTO task (channel_id, video_id, playlist_id, due_at, state, attempts, version, changed_at, temporary_failures)
                VALUES (42, 'v', 'p', 0, 'OPEN', 0, 1, 0, 0)
                """,
            ).update()
        }

        assertTrue(refused.isFailure, "a task of a channel that does not exist was stored")
    }
}
