package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.testcontainers.postgresql.PostgreSQLContainer
import java.nio.file.Path
import java.sql.DriverManager
import java.time.Clock
import java.util.UUID

/**
 * Like DEC Q73: one PostgreSQL server (postgres:18-alpine through Testcontainers) for all ITs of a run; every test
 * gets its own empty database on it.
 */
object ServicePostgresTestDatabase {
    const val IMAGE = "postgres:18-alpine"

    val server: PostgreSQLContainer by lazy { PostgreSQLContainer(IMAGE).also { it.start() } }

    /** A new, empty database on [server]; returns its name. */
    fun createDatabase(): String {
        val name = "playlistservice_" + UUID.randomUUID().toString().replace("-", "")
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

    /** A new database migrated as the service migrates it (no backup folder is touched for PostgreSQL). */
    fun migrated(): HikariDataSource {
        val dataSource = dataSource(createDatabase())
        val vendor = ServiceDatabaseVendor.POSTGRESQL
        ServiceMigrations.migrate(ServiceMigrations.flyway(dataSource, vendor), vendor, Path.of("no-folder-for-postgresql"), Clock.systemUTC())
        return dataSource
    }
}
