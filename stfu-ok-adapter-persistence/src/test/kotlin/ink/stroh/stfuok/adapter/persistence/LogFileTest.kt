package ink.stroh.stfuok.adapter.persistence

import org.springframework.boot.SpringApplication
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q112: the log file goes to the folder "logs" beside stfu-ok.db (the stfu-ok app data folder). */
class LogFileTest {

    private fun environment(vararg commandLine: Pair<String, String>) = StandardEnvironment().apply {
        propertySources.addFirst(MapPropertySource("commandLine", mapOf(*commandLine)))
    }

    @Test
    fun theLogFileIsInTheFolderLogsBesideTheDatabase() {
        val environment = environment("stfuok.database.file" to Path.of("data", "stfu-ok.db").toString())

        LogFile().postProcessEnvironment(environment, SpringApplication())

        assertEquals(Path.of("data", "logs", "stfu-ok.log").toAbsolutePath().toString(), environment.getProperty("logging.file.name"))
    }

    /** A log file or folder given on the command line or in the environment wins. */
    @Test
    fun aGivenLogFileOrFolderIsKept() {
        val named = environment("logging.file.name" to "own.log")
        val folder = environment("logging.file.path" to "own-logs")

        listOf(named, folder).forEach { LogFile().postProcessEnvironment(it, SpringApplication()) }

        assertEquals(listOf("own.log", null), listOf(named.getProperty("logging.file.name"), folder.getProperty("logging.file.name")))
    }
}
