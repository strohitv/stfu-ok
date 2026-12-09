package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.testkit.ArchiveRepositoryContract
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path
import java.time.Instant
import kotlin.test.assertEquals



class JdbcArchiveRepositoryTest : ArchiveRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val dataSource by lazy { TestDatabase.seeded(directory) }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): ArchiveRepository = JdbcArchiveRepository(Database(dataSource))


    /** DEC Q68: points in time are stored as epoch milliseconds, the same on every vendor. */
    @Test
    fun pointsInTimeAreStoredAsEpochMilliseconds() {
        val archivedAt = Instant.parse("2026-01-01T10:00:00.123Z")
        createRepository().add(ArchiveEntry(TestAccounts.A.id, "/videos/1.mp4", null, archivedAt))

        val stored = JdbcClient.create(dataSource).sql("SELECT archived_at, typeof(archived_at) FROM archive_entry")
            .query { rs, _ -> rs.getLong(1) to rs.getString(2) }.single()

        assertEquals(archivedAt.toEpochMilli() to "integer", stored)
    }
}
