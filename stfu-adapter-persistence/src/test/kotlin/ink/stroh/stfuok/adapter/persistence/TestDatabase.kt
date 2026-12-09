package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.nio.file.Path

/** A migrated SQLite file in [directory] for one test. */
object TestDatabase {
    const val SQLITE_LOCATION = "classpath:db/migration/sqlite"

    fun migrated(directory: Path, name: String = "stfu.db"): HikariDataSource {
        val dataSource = SqliteDataSource.create(directory.resolve(name))
        Flyway.configure().dataSource(dataSource).locations(SQLITE_LOCATION).load().migrate()
        return dataSource
    }
}
