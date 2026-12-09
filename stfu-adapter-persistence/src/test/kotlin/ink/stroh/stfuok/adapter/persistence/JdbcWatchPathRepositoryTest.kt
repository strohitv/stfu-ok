package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import ink.stroh.stfuok.testkit.WatchPathRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path

class JdbcWatchPathRepositoryTest : WatchPathRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val database by lazy { TestDatabase.seeded(directory) }

    @AfterEach
    fun close() = database.close()

    override fun createRepository(): WatchPathRepository = JdbcWatchPathRepository(JdbcClient.create(database))
}
