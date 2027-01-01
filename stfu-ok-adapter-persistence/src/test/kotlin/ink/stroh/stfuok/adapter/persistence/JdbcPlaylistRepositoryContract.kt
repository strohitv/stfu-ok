package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.testkit.PlaylistRepositoryContract
import org.junit.jupiter.api.AfterEach

abstract class JdbcPlaylistRepositoryContract : PlaylistRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.seeded() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): PlaylistRepository = JdbcPlaylistRepository(Database(dataSource))
}
