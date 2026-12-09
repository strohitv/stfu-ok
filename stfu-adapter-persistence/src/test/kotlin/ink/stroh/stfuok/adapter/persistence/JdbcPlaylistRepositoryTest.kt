package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.testkit.PlaylistRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class JdbcPlaylistRepositoryTest : PlaylistRepositoryContract() {
    @TempDir
    lateinit var directory: Path

    private val dataSource by lazy { TestDatabase.seeded(directory) }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): PlaylistRepository = JdbcPlaylistRepository(Database(dataSource))
}
