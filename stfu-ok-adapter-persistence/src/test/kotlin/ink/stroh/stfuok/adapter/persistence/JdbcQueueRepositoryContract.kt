package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.testkit.QueueRepositoryContract
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFails

abstract class JdbcQueueRepositoryContract : QueueRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.seeded() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): QueueRepository = JdbcQueueRepository(Database(dataSource))

    /** spec/11: an entry and its resume data are written together or not at all. */
    @Test
    fun aFailedWriteOfTheResumeDataLeavesTheEntryAsItWas() {
        val repository = createRepository()
        val added = repository.add(entry(TestAccounts.A.id, "/videos/1.mp4"))
        vendor.refuseInserts(JdbcClient.create(dataSource), "upload_resume")
        val resume = ResumeData("session-1", 256, 1024, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))

        assertFails { repository.update(added.copy(state = JobState.RUNNING, resumeData = resume)) }
        assertEquals(added, repository.find(added.id))
    }
}
