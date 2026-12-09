package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.testkit.AutoUploaderSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach

abstract class JdbcAutoUploaderSettingsRepositoryContract : AutoUploaderSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): AutoUploaderSettingsRepository = JdbcAutoUploaderSettingsRepository(Database(dataSource))
}
