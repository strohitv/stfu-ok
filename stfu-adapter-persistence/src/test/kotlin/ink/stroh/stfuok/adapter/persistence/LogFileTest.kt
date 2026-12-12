package ink.stroh.stfuok.adapter.persistence

import org.springframework.boot.SpringApplication
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q112: the log file goes to the folder "logs" beside stfu.db (the stfu-ok app data folder). */
class LogFileTest {

    private fun environment(vararg commandLine: Pair<String, String>) = StandardEnvironment().apply {
        propertySources.addFirst(MapPropertySource("commandLine", mapOf(*commandLine)))
    }

    @Test
    fun theLogFileIsInTheFolderLogsBesideTheDatabase() {
        val environment = environment("stfu.database.file" to Path.of("data", "stfu.db").toString())

        LogFile().postProcessEnvironment(environment, SpringApplication())

        assertEquals(Path.of("data", "logs", "stfu-ok.log").toAbsolutePath().toString(), environment.getProperty("logging.file.name"))
    }
}
