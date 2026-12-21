package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.jdbc.PersistenceCheck
import ink.stroh.stfuok.jdbc.SqliteDataSource
import java.nio.file.Path

/** The connection pool of the service's database (PS3 P5): its SQLite file, never in memory. */
object ServiceDataSource {
    fun open(settings: ServiceDatabaseSettings, environment: Map<String, String>): HikariDataSource = when (settings.vendor) {
        ServiceDatabaseVendor.SQLITE -> sqlite(settings.sqliteFile).also { PersistenceCheck.verify(it.jdbcUrl) }
        ServiceDatabaseVendor.POSTGRESQL -> throw ServiceDatabaseException("PostgreSQL is not supported yet")
    }

    fun sqlite(file: Path): HikariDataSource = SqliteDataSource.create(file, "playlistservice-sqlite")
}
