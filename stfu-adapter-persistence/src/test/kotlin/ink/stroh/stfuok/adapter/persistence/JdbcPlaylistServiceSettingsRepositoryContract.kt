package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.testkit.PlaylistServiceSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach

abstract class JdbcPlaylistServiceSettingsRepositoryContract : PlaylistServiceSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): PlaylistServiceSettingsRepository = JdbcPlaylistServiceSettingsRepository(Database(dataSource))
}
