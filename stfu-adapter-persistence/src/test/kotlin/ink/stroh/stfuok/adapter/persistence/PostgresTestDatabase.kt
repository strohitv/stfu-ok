package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.testcontainers.postgresql.PostgreSQLContainer
import java.sql.DriverManager
import java.util.UUID

/**
 * DEC Q73: one PostgreSQL server (postgres:18-alpine through Testcontainers) for all ITs of a run; every test gets
 * its own empty database on it, so tests never see each other's data.
 */
object PostgresTestDatabase {
    const val IMAGE = "postgres:18-alpine"
    const val POSTGRESQL_LOCATION = "classpath:db/migration/postgresql"

    val server: PostgreSQLContainer by lazy { PostgreSQLContainer(IMAGE).also { it.start() } }

    /** A new, empty database on [server]; returns its name. */
    fun createDatabase(): String {
        val name = "stfu_" + UUID.randomUUID().toString().replace("-", "")
        DriverManager.getConnection(server.jdbcUrl, server.username, server.password).use { connection ->
            connection.createStatement().use { it.execute("CREATE DATABASE $name") }
        }
        return name
    }

    fun dataSource(databaseName: String): HikariDataSource = HikariDataSource(
        HikariConfig().apply {
            jdbcUrl = "jdbc:postgresql://${server.host}:${server.firstMappedPort}/$databaseName"
            username = server.username
            password = server.password
            maximumPoolSize = 4
        },
    )

    fun migrated(): HikariDataSource {
        val dataSource = dataSource(createDatabase())
        Flyway.configure().dataSource(dataSource).locations(POSTGRESQL_LOCATION).load().migrate()
        return dataSource
    }
}
