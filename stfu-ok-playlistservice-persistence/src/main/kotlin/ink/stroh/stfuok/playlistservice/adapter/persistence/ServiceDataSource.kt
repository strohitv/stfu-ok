package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.jdbc.ConnectionFailure
import ink.stroh.stfuok.jdbc.ConnectionProblem
import ink.stroh.stfuok.jdbc.PersistenceCheck
import ink.stroh.stfuok.jdbc.SqliteDataSource
import java.nio.file.Path

/**
 * The connection pool of the service's database (PS3 P5): its SQLite file, never in memory; or a PostgreSQL server,
 * whose failure ends the start with the kind of problem (no fallback to SQLite, like DEC Q76).
 */
object ServiceDataSource {
    const val POSTGRES_POOL_SIZE = 10

    /** [environment] gives the PostgreSQL password variable (ServicePostgresPassword). */
    fun open(settings: ServiceDatabaseSettings, environment: Map<String, String>): HikariDataSource = when (settings.vendor) {
        ServiceDatabaseVendor.SQLITE -> sqlite(settings.sqliteFile).also { PersistenceCheck.verify(it.jdbcUrl) }
        ServiceDatabaseVendor.POSTGRESQL -> postgres(settings.postgres, ServicePostgresPassword.resolve(environment, settings.postgres.passwordFile))
    }

    fun sqlite(file: Path): HikariDataSource = SqliteDataSource.create(file, "playlistservice-sqlite")

    private fun postgres(settings: ServicePostgresSettings, password: String?): HikariDataSource = try {
        HikariDataSource(
            HikariConfig().apply {
                jdbcUrl = "jdbc:postgresql://${settings.host}:${settings.port}/${settings.name}"
                username = settings.user
                this.password = password
                maximumPoolSize = POSTGRES_POOL_SIZE
                poolName = "playlistservice-postgresql"
            },
        )
    } catch (failure: RuntimeException) {
        throw ServiceDatabaseException(
            "The PostgreSQL database ${settings.name} on ${settings.host}:${settings.port} (user ${settings.user}) cannot be opened: " +
                "${text(ConnectionFailure.problem(failure))} (driver: ${ConnectionFailure.detail(failure)})",
            failure,
        )
    }

    private fun text(problem: ConnectionProblem) = when (problem) {
        ConnectionProblem.SERVER_UNREACHABLE -> "the server cannot be reached"
        ConnectionProblem.SIGN_IN_REFUSED -> "the server refused the sign-in"
        ConnectionProblem.DATABASE_MISSING -> "the database does not exist"
        ConnectionProblem.CONNECTION_FAILED -> "the connection failed"
    }
}
