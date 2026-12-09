package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.testkit.UpdaterSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach

abstract class JdbcUpdaterSettingsRepositoryContract : UpdaterSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): UpdaterSettingsRepository = JdbcUpdaterSettingsRepository(Database(dataSource))
}
