package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.testkit.ChannelRepositoryContract
import kotlin.test.AfterTest

/** The channel contract on PostgreSQL (PS3 test 13). */
class PostgresChannelRepositoryIT : ChannelRepositoryContract() {

    private val dataSource by lazy { ServicePostgresTestDatabase.migrated() }

    @AfterTest
    fun close() = dataSource.close()

    override fun createRepository(): ChannelRepository = JdbcChannelRepository(Database(dataSource))
}
