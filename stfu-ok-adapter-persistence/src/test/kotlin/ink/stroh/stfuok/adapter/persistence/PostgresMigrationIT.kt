package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.springframework.jdbc.core.simple.JdbcClient

/** spec/11 "tests", DEC Q73: the migration contract on PostgreSQL. */
class PostgresMigrationIT : MigrationContract() {

    override fun migratedDatabase(): HikariDataSource = PostgresTestDatabase.migrated()

    override fun emptyDatabase(): HikariDataSource = PostgresTestDatabase.dataSource(PostgresTestDatabase.createDatabase())

    override val location = PostgresTestDatabase.POSTGRESQL_LOCATION

    override fun tableNames(jdbc: JdbcClient): List<String?> =
        jdbc.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = current_schema() AND table_type = 'BASE TABLE' ORDER BY table_name")
            .query(String::class.java).list()
}
