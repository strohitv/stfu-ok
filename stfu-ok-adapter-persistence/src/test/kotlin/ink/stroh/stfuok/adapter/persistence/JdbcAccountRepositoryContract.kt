package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.testkit.AccountRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.springframework.jdbc.core.simple.JdbcClient

abstract class JdbcAccountRepositoryContract : AccountRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val database by lazy { vendor.migrated() }

    @AfterEach
    fun close() = database.close()

    override fun createRepository(): AccountRepository = JdbcAccountRepository(JdbcClient.create(database))
}
