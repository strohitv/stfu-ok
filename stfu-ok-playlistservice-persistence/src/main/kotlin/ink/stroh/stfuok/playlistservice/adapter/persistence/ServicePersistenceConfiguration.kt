package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.core.env.Environment
import java.nio.file.Path
import java.time.Clock

/**
 * PS3 P11: the service's persistence for PS5 to import (no auto-configuration): the instance folder, the database
 * chosen by the stfuok.playlistservice.database.* keys (command line, environment, then playlistservice.properties in the
 * folder), opened and migrated once at start, and the repositories.
 *
 * Deliberately no @Configuration: stfu-ok scans ink.stroh.stfuok and must never pick it up; PS5 brings it in with
 * @Import, which still runs its @Bean methods.
 */
class ServicePersistenceConfiguration {

    /** The instance folder (PS3 P4); the token store lives in it too. */
    @Bean(FOLDER_BEAN)
    fun playlistServiceFolder(environment: Environment): Path =
        ServiceFolder.of(environment::getProperty, System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())

    @Bean
    fun serviceDatabaseSettings(environment: Environment, @Qualifier(FOLDER_BEAN) folder: Path): ServiceDatabaseSettings =
        ServiceDatabaseSettings.from(ServicePropertiesFile.lookup(environment::getProperty, folder), folder)

    /** Opened and migrated before any repository uses it (PS3 P7: SQLite backed up first). */
    @Bean
    fun serviceDataSource(settings: ServiceDatabaseSettings, @Qualifier(FOLDER_BEAN) folder: Path, clock: Clock): HikariDataSource =
        ServiceDataSource.open(settings, System.getenv()).also { dataSource ->
            try {
                ServiceMigrations.migrate(ServiceMigrations.flyway(dataSource, settings.vendor), settings.vendor, folder, clock)
            } catch (failure: RuntimeException) {
                dataSource.close()
                throw failure
            }
        }

    @Bean
    fun channelRepository(dataSource: HikariDataSource): ChannelRepository = JdbcChannelRepository(Database(dataSource))

    @Bean
    fun taskRepository(dataSource: HikariDataSource): TaskRepository = JdbcTaskRepository(Database(dataSource))

    companion object {
        const val FOLDER_BEAN = "playlistServiceFolder"
    }
}
