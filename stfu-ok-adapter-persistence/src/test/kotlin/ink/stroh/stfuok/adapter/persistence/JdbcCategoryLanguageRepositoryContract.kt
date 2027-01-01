package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import ink.stroh.stfuok.testkit.CategoryLanguageRepositoryContract
import org.junit.jupiter.api.AfterEach

abstract class JdbcCategoryLanguageRepositoryContract : CategoryLanguageRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.seeded() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): CategoryLanguageRepository = JdbcCategoryLanguageRepository(Database(dataSource))
}
