package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.jdbc.SqliteDataSource
import ink.stroh.stfuok.jdbc.BackupBeforeMigration
import ink.stroh.stfuok.jdbc.PersistenceCheck
import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import java.time.Clock

/**
 * The persistence adapter (spec/11, DEC Q67-Q76): SQLite by default (stfuok.database.file, else the application data
 * directory), checked to be a file and backed up before a migration; or the user's PostgreSQL server
 * (stfuok.database.vendor=postgresql). Flyway migrates from db/migration/{vendor}.
 */
@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {

    @Bean
    fun databaseSettings(environment: Environment): DatabaseSettings = DatabaseSettings.from(
        environment::getProperty,
        DatabaseLocation.defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv()),
    )

    /** The credential store is asked for the PostgreSQL password only when neither variable nor file gives it (DEC Q92). */
    @Bean
    fun dataSource(settings: DatabaseSettings, credentials: CredentialStore): HikariDataSource = when (settings.vendor) {
        DatabaseVendor.SQLITE -> SqliteDataSource.create(settings.sqliteFile).also { PersistenceCheck.verify(it.jdbcUrl) }
        DatabaseVendor.POSTGRESQL -> PostgresDataSource.open(
            settings.postgres,
            PostgresPassword.resolve(System.getenv(), settings.postgres.passwordFile, credentials),
        )
    }

    /** DEC Q76: no automatic backup of the user's PostgreSQL server; the README points to pg_dump. */
    @Bean
    fun flywayMigrationStrategy(settings: DatabaseSettings, clock: Clock): FlywayMigrationStrategy = when (settings.vendor) {
        DatabaseVendor.SQLITE -> {
            val backup = BackupBeforeMigration(settings.sqliteFile.toAbsolutePath().resolveSibling("backups"), clock)
            FlywayMigrationStrategy { backup.migrate(it) }
        }
        DatabaseVendor.POSTGRESQL -> FlywayMigrationStrategy { it.migrate() }
    }

    /** Used only after Flyway has migrated the file. */
    @Bean
    @DependsOnDatabaseInitialization
    fun database(dataSource: HikariDataSource): Database = Database(dataSource)

    @Bean
    fun accountRepository(database: Database): AccountRepository = JdbcAccountRepository(database.jdbc)

    @Bean
    fun watchPathRepository(database: Database): WatchPathRepository = JdbcWatchPathRepository(database.jdbc)

    @Bean
    fun templateRepository(database: Database): TemplateRepository = JdbcTemplateRepository(database)

    @Bean
    fun queueRepository(database: Database): QueueRepository = JdbcQueueRepository(database)

    @Bean
    fun archiveRepository(database: Database): ArchiveRepository = JdbcArchiveRepository(database)

    @Bean
    fun playlistRepository(database: Database): PlaylistRepository = JdbcPlaylistRepository(database)

    @Bean
    fun categoryLanguageRepository(database: Database): CategoryLanguageRepository = JdbcCategoryLanguageRepository(database)

    @Bean
    fun transactionPort(database: Database): TransactionPort = JdbcTransactions(database)

    @Bean
    fun autoUploaderSettingsRepository(database: Database): AutoUploaderSettingsRepository = JdbcAutoUploaderSettingsRepository(database)

    @Bean
    fun updaterSettingsRepository(database: Database): UpdaterSettingsRepository = JdbcUpdaterSettingsRepository(database)

    @Bean
    fun endActionSettingsRepository(database: Database): EndActionSettingsRepository = JdbcEndActionSettingsRepository(database)

    /** DEC X3, Q242: the chosen language. */
    @Bean
    fun uiSettingsRepository(database: Database): UiSettingsRepository = JdbcUiSettingsRepository(database)

    @Bean
    fun templateSettingsRepository(database: Database): TemplateSettingsRepository = JdbcTemplateSettingsRepository(database)

    @Bean
    fun legacyCSharpSettingsRepository(database: Database): LegacyCSharpSettingsRepository = JdbcLegacyCSharpSettingsRepository(database)

    @Bean
    fun playlistServiceSettingsRepository(database: Database): PlaylistServiceSettingsRepository =
        JdbcPlaylistServiceSettingsRepository(database)
}
