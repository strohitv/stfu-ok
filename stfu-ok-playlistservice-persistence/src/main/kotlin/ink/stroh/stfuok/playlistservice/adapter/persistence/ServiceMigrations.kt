package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.BackupBeforeMigration
import org.flywaydb.core.Flyway
import java.nio.file.Path
import java.time.Clock
import javax.sql.DataSource

/** The service's Flyway migrations, one folder per vendor (DEC Q290), apart from stfu-ok's db/migration. */
object ServiceMigrations {
    const val BACKUP_PREFIX = "playlistservice"

    fun location(vendor: ServiceDatabaseVendor): String = "classpath:db/playlistservice/${vendor.name.lowercase()}"

    fun flyway(dataSource: DataSource, vendor: ServiceDatabaseVendor): Flyway =
        Flyway.configure().dataSource(dataSource).locations(location(vendor)).load()

    /**
     * PS3 P7: a non-empty SQLite file is copied to backups/ in [folder] before it is migrated (newest ten kept);
     * PostgreSQL is migrated without a copy (DEC Q76, the README points to pg_dump).
     */
    fun migrate(flyway: Flyway, vendor: ServiceDatabaseVendor, folder: Path, clock: Clock) {
        when (vendor) {
            ServiceDatabaseVendor.SQLITE -> BackupBeforeMigration(folder.resolve("backups"), clock, BACKUP_PREFIX).migrate(flyway)
            ServiceDatabaseVendor.POSTGRESQL -> flyway.migrate()
        }
    }
}
