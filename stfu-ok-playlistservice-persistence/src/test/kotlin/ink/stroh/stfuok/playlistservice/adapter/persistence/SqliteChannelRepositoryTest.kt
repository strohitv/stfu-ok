package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.testkit.ChannelRepositoryContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.AfterTest

/** The channel contract on the service's SQLite file (PS3 test 8). */
class SqliteChannelRepositoryTest : ChannelRepositoryContract() {

    @TempDir
    lateinit var folder: Path

    private val dataSource by lazy { ServiceTestDatabase.migrated(folder) }

    @AfterTest
    fun close() = dataSource.close()

    override fun createRepository(): ChannelRepository = JdbcChannelRepository(Database(dataSource))
}
