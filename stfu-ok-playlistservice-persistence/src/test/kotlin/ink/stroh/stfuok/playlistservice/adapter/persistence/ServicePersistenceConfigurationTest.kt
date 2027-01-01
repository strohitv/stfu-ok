package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS3 P11, test 20: the beans PS5 imports, on SQLite in the instance folder. */
class ServicePersistenceConfigurationTest {

    @TempDir
    lateinit var folder: Path

    @Test
    fun theRepositoriesWorkOnAMigratedFileInTheInstanceFolder() {
        ApplicationContextRunner()
            .withUserConfiguration(ServicePersistenceConfiguration::class.java)
            .withBean(Clock::class.java, { Clock.systemUTC() })
            .withPropertyValues("stfuok.playlistservice.folder=$folder")
            .run { context ->
                val channel = context.getBean(ChannelRepository::class.java).add("Strohi", "UC-1")

                assertEquals(listOf(channel), context.getBean(ChannelRepository::class.java).list())
                assertEquals(emptyList(), context.getBean(TaskRepository::class.java).list())
                assertEquals(folder, context.getBean(ServicePersistenceConfiguration.FOLDER_BEAN, Path::class.java))
                assertTrue(Files.isRegularFile(folder.resolve("playlistservice.db")))
            }
    }

    @Test
    fun theDatabaseFileInTheFolderChoosesTheDatabase() {
        Files.writeString(folder.resolve("playlistservice.properties"), "stfuok.playlistservice.database.vendor=mysql\n")

        ApplicationContextRunner()
            .withUserConfiguration(ServicePersistenceConfiguration::class.java)
            .withBean(Clock::class.java, { Clock.systemUTC() })
            .withPropertyValues("stfuok.playlistservice.folder=$folder")
            .run { context ->
                assertEquals(
                    "Unknown database 'mysql' in stfuok.playlistservice.database.vendor; use sqlite or postgresql",
                    generateSequence(context.startupFailure) { it.cause }.filterIsInstance<ServiceDatabaseException>().first().message,
                )
            }
    }
}
