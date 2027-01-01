package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.testkit.TemplateRepositoryContract
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import org.springframework.jdbc.core.simple.JdbcClient

abstract class JdbcTemplateRepositoryContract : TemplateRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    /** Stored through [TemplateRepository.add], which numbers from 1 in an empty table like the contract does. */
    override fun createRepository(vararg templates: Template): TemplateRepository {
        val accounts = JdbcAccountRepository(JdbcClient.create(dataSource))
        listOf(TestAccounts.A, TestAccounts.B).forEach(accounts::save)
        val repository = JdbcTemplateRepository(Database(dataSource))
        templates.forEach { check(repository.add(it).id == it.id) { "template ${it.id} got another id" } }
        return repository
    }
}
