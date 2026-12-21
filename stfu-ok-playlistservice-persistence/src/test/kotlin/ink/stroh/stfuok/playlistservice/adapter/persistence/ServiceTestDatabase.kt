package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.nio.file.Path

/** A migrated SQLite file of the service in [folder] for one test. */
object ServiceTestDatabase {
    fun migrated(folder: Path, name: String = "playlistservice.db"): HikariDataSource {
        val dataSource = ServiceDataSource.sqlite(folder.resolve(name))
        Flyway.configure().dataSource(dataSource).locations(ServiceMigrations.location(ServiceDatabaseVendor.SQLITE)).load().migrate()
        return dataSource
    }
}
