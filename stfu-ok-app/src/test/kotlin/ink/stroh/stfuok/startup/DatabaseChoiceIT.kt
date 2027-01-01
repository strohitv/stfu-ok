package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.adapter.persistence.DatabaseProblem
import ink.stroh.stfuok.adapter.persistence.DatabaseStartException
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

/** spec/11 "database selection", DEC Q75: the app reads database.properties beside the database file at startup. */
@ExtendWith(OutputCaptureExtension::class)
class DatabaseChoiceIT {

    @TempDir
    lateinit var directory: Path

    private fun start() = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
        .web(WebApplicationType.NONE)
        .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")

    @Test
    fun theChoiceInDatabasePropertiesIsReadAtStartup() {
        Files.writeString(directory.resolve("database.properties"), "stfuok.database.vendor=mysql\n")

        val failure = assertFails { start().close() }

        val cause = generateSequence(failure) { it.cause }.filterIsInstance<DatabaseStartException>().firstOrNull()
        assertEquals(DatabaseProblem.UNKNOWN_VENDOR, cause?.problem)
    }

    /** DEC Q76: one German message, not a stack trace. */
    @Test
    fun aDatabaseProblemIsReportedAsItsGermanMessage(output: CapturedOutput) {
        Files.writeString(directory.resolve("database.properties"), "stfuok.database.vendor=mysql\n")

        assertFails { start().close() }

        val report = output.out.substringAfter("APPLICATION FAILED TO START", "")
        assertTrue("Unbekannte Datenbank „mysql“ in stfuok.database.vendor" in report, "the German message is in the report")
        assertTrue("Prüfe die Datei database.properties" in report, "the German hint is in the report")
    }
}
