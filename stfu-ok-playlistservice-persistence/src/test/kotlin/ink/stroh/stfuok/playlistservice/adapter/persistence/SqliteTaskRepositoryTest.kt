package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.testkit.TaskRepositoryContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.AfterTest

/** The task contract on the service's SQLite file (PS3 test 9). */
class SqliteTaskRepositoryTest : TaskRepositoryContract() {

    @TempDir
    lateinit var folder: Path

    private val dataSource by lazy { ServiceTestDatabase.migrated(folder) }

    @AfterTest
    fun close() = dataSource.close()

    override fun createRepository(): TaskRepository = JdbcTaskRepository(Database(dataSource))

    override fun createChannel(youTubeChannelId: String): ChannelId =
        JdbcChannelRepository(Database(dataSource)).add("Channel $youTubeChannelId", youTubeChannelId).id
}
