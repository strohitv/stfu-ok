package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource

/** PS3 test 10 on PostgreSQL (test 13). */
class PostgresServiceRepositoryRulesIT : ServiceRepositoryRulesContract() {

    override fun migratedDatabase(): HikariDataSource = ServicePostgresTestDatabase.migrated()
}
