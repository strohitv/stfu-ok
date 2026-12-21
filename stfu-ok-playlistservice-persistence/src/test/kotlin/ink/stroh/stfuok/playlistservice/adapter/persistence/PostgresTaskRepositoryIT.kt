package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import ink.stroh.stfuok.playlistservice.testkit.TaskRepositoryContract
import kotlin.test.AfterTest

/** The task contract on PostgreSQL (PS3 test 13). */
class PostgresTaskRepositoryIT : TaskRepositoryContract() {

    private val dataSource by lazy { ServicePostgresTestDatabase.migrated() }

    @AfterTest
    fun close() = dataSource.close()

    override fun createRepository(): TaskRepository = JdbcTaskRepository(Database(dataSource))

    override fun createChannel(youTubeChannelId: String): ChannelId =
        JdbcChannelRepository(Database(dataSource)).add("Channel $youTubeChannelId", youTubeChannelId).id
}
