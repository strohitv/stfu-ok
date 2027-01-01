package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.SpringApplication
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "small configuration file", DEC Q75: database.properties beside stfu-ok.db, read at startup. */
class DatabasePropertiesFileTest {

    @TempDir
    lateinit var directory: Path

    /** An environment whose command line names the database file in [directory]. */
    private fun environment(vararg commandLine: Pair<String, String>) = StandardEnvironment().apply {
        propertySources.addFirst(
            MapPropertySource("commandLine", mapOf("stfuok.database.file" to directory.resolve("stfu-ok.db").toString()) + commandLine),
        )
    }

    private fun writeFile(vararg lines: String) {
        Files.write(directory.resolve(DatabasePropertiesFile.FILE_NAME), lines.toList())
    }

    @Test
    fun theKeysOfTheFileBesideTheDatabaseBecomeProperties() {
        writeFile("stfuok.database.vendor=postgresql", "stfuok.database.postgresql.host=db.local")
        val environment = environment()

        DatabasePropertiesFile().postProcessEnvironment(environment, SpringApplication())

        assertEquals(
            listOf("postgresql", "db.local"),
            listOf(environment.getProperty("stfuok.database.vendor"), environment.getProperty("stfuok.database.postgresql.host")),
        )
    }

    /** The file is optional: without it SQLite stays the default. */
    @Test
    fun withoutTheFileNothingIsAdded() {
        val environment = environment()
        val before = environment.propertySources.map { it.name }

        DatabasePropertiesFile().postProcessEnvironment(environment, SpringApplication())

        assertEquals(before, environment.propertySources.map { it.name })
    }

    /** DEC Q75: the same keys on the command line or in the environment override the file. */
    @Test
    fun theCommandLineWinsOverTheFile() {
        writeFile("stfuok.database.vendor=postgresql")
        val environment = environment("stfuok.database.vendor" to "sqlite")

        DatabasePropertiesFile().postProcessEnvironment(environment, SpringApplication())

        assertEquals("sqlite", environment.getProperty("stfuok.database.vendor"))
    }
}
