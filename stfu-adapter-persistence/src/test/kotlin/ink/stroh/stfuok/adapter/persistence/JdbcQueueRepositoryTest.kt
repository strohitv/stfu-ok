package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.testkit.QueueRepositoryContract
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFails



class JdbcQueueRepositoryTest : QueueRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val dataSource by lazy { TestDatabase.seeded(directory) }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): QueueRepository = JdbcQueueRepository(Database(dataSource))


    /** spec/11: an entry and its resume data are written together or not at all. */
    @Test
    fun aFailedWriteOfTheResumeDataLeavesTheEntryAsItWas() {
        val repository = createRepository()
        val added = repository.add(entry(TestAccounts.A.id, "/videos/1.mp4"))
        JdbcClient.create(dataSource)
            .sql("CREATE TRIGGER refuse_resume BEFORE INSERT ON upload_resume BEGIN SELECT RAISE(ABORT, 'disk full'); END")
            .update()
        val resume = ResumeData("session-1", 256, 1024, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))

        assertFails { repository.update(added.copy(state = JobState.RUNNING, resumeData = resume)) }
        assertEquals(added, repository.find(added.id))
    }
}
