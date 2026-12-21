package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.springframework.jdbc.core.simple.JdbcClient

/** The migration contract on PostgreSQL (DEC Q73). */
class PostgresServiceMigrationIT : ServiceMigrationContract() {

    override fun migratedDatabase(): HikariDataSource = ServicePostgresTestDatabase.migrated()

    override fun tableNames(jdbc: JdbcClient): List<String?> =
        jdbc.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = current_schema() AND table_type = 'BASE TABLE' ORDER BY table_name")
            .query(String::class.java).list()
}
