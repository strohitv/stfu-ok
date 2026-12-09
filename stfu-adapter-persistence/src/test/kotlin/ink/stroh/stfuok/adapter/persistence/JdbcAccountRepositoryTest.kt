package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.testkit.AccountRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path

class JdbcAccountRepositoryTest : AccountRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val database by lazy { TestDatabase.migrated(directory) }

    @AfterEach
    fun close() = database.close()

    override fun createRepository(): AccountRepository = JdbcAccountRepository(JdbcClient.create(database))
}
