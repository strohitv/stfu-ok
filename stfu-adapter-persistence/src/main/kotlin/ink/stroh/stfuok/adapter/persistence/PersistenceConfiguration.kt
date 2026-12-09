package ink.stroh.stfuok.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Path
import java.time.Clock

/**
 * The persistence adapter (spec/11, DEC Q67-Q72): the SQLite file (stfu.database.file, else the application data
 * directory), checked to be a file; Flyway migrates it from db/migration/{vendor} after a backup.
 */
@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {

    @Bean
    fun databaseFile(@Value("\${stfu.database.file:}") configured: String): DatabaseFile = DatabaseFile(
        configured.takeIf { it.isNotBlank() }?.let { Path.of(it) }
            ?: DatabaseLocation.defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv()),
    )

    @Bean
    fun dataSource(file: DatabaseFile): HikariDataSource =
        SqliteDataSource.create(file.path).also { PersistenceCheck.verify(it.jdbcUrl) }

    @Bean
    fun flywayMigrationStrategy(file: DatabaseFile, clock: Clock): FlywayMigrationStrategy {
        val backup = BackupBeforeMigration(file.path.toAbsolutePath().resolveSibling("backups"), clock)
        return FlywayMigrationStrategy { backup.migrate(it) }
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
    fun transactionPort(database: Database): TransactionPort = JdbcTransactions(database)
}

/** Where the database of this run lives. */
data class DatabaseFile(val path: Path)
