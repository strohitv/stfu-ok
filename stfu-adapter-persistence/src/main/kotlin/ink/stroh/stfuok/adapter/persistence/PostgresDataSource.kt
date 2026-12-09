package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariConfig

/** The connection pool for the user's PostgreSQL server (spec/11, DEC Q76: ten connections). */
object PostgresDataSource {
    const val POOL_SIZE = 10

    fun config(settings: PostgresSettings, password: String?): HikariConfig = HikariConfig().apply {
        jdbcUrl = "jdbc:postgresql://${settings.host}:${settings.port}/${settings.name}"
        username = settings.user
        this.password = password
        maximumPoolSize = POOL_SIZE
        poolName = "stfu-postgresql"
    }
}
