package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.testkit.QueueRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class JdbcQueueRepositoryTest : QueueRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val dataSource by lazy { TestDatabase.seeded(directory) }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): QueueRepository = JdbcQueueRepository(Database(dataSource))
}
