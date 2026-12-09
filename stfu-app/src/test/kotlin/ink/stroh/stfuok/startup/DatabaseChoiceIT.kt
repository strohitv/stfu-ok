package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.adapter.persistence.DatabaseProblem
import ink.stroh.stfuok.adapter.persistence.DatabaseStartException
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** spec/11 "database selection", DEC Q75: the app reads database.properties beside the database file at startup. */
class DatabaseChoiceIT {

    @TempDir
    lateinit var directory: Path

    private fun start() = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
        .web(WebApplicationType.NONE)
        .run("--stfu.database.file=${directory.resolve("stfu.db")}")

    @Test
    fun theChoiceInDatabasePropertiesIsReadAtStartup() {
        Files.writeString(directory.resolve("database.properties"), "stfu.database.vendor=mysql\n")

        val failure = assertFails { start().close() }

        val cause = generateSequence(failure) { it.cause }.filterIsInstance<DatabaseStartException>().firstOrNull()
        assertEquals(DatabaseProblem.UNKNOWN_VENDOR, cause?.problem)
    }
}
