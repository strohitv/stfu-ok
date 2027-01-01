package ink.stroh.stfuok.jdbc

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.nio.file.Files
import java.nio.file.Path

/** The connection pool for the SQLite file (spec/11): WAL, enforced foreign keys, a busy timeout, few connections. */
object SqliteDataSource {
    const val POOL_SIZE = 4
    const val BUSY_TIMEOUT_MILLIS = 5000

    fun create(file: Path, poolName: String = "stfu-ok-sqlite"): HikariDataSource {
        file.toAbsolutePath().parent?.let { Files.createDirectories(it) }
        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:sqlite:${file.toAbsolutePath()}"
            maximumPoolSize = POOL_SIZE
            this.poolName = poolName
            addDataSourceProperty("foreign_keys", "true")
            addDataSourceProperty("journal_mode", "WAL")
            addDataSourceProperty("busy_timeout", BUSY_TIMEOUT_MILLIS.toString())
        }
        return HikariDataSource(config)
    }
}
