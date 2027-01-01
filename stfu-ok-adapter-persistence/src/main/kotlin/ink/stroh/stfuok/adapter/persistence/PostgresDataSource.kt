package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.jdbc.ConnectionFailure

/** The connection pool for the user's PostgreSQL server (spec/11, DEC Q76: ten connections). */
object PostgresDataSource {
    const val POOL_SIZE = 10

    fun config(settings: PostgresSettings, password: String?): HikariConfig = HikariConfig().apply {
        jdbcUrl = "jdbc:postgresql://${settings.host}:${settings.port}/${settings.name}"
        username = settings.user
        this.password = password
        maximumPoolSize = POOL_SIZE
        poolName = "stfu-ok-postgresql"
    }

    /** Opens the pool with one connection; a failure ends the start with the kind of problem (DEC Q76). */
    fun open(settings: PostgresSettings, password: String?): HikariDataSource = try {
        HikariDataSource(config(settings, password))
    } catch (failure: RuntimeException) {
        throw DatabaseStartException(
            DatabaseProblem.of(ConnectionFailure.problem(failure)),
            listOf(settings.host, settings.port.toString(), settings.name, settings.user, ConnectionFailure.detail(failure)),
            failure,
        )
    }
}
