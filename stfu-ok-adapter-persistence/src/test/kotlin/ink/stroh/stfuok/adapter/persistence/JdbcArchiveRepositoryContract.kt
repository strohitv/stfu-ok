package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.testkit.ArchiveRepositoryContract
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.Instant
import kotlin.test.assertEquals

abstract class JdbcArchiveRepositoryContract : ArchiveRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.seeded() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): ArchiveRepository = JdbcArchiveRepository(Database(dataSource))

    /** DEC Q68: points in time are stored as epoch milliseconds, the same on every vendor. */
    @Test
    fun pointsInTimeAreStoredAsEpochMilliseconds() {
        val archivedAt = Instant.parse("2026-01-01T10:00:00.123Z")
        createRepository().add(ArchiveEntry(TestAccounts.A.id, "/videos/1.mp4", null, archivedAt))

        val stored = JdbcClient.create(dataSource).sql("SELECT archived_at FROM archive_entry").query(Long::class.java).single()

        assertEquals(archivedAt.toEpochMilli() to vendor.integerType, stored to vendor.storedType(JdbcClient.create(dataSource), "archive_entry", "archived_at"))
    }
}
