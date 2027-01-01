package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import ink.stroh.stfuok.testkit.UiSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach

/** DEC X3, Q242: the language on app_setting, key "ui.language", on both vendors. */
abstract class JdbcUiSettingsRepositoryContract : UiSettingsRepositoryContract() {
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): UiSettingsRepository = JdbcUiSettingsRepository(Database(dataSource))
}
