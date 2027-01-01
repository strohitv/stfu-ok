package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ExportAll
import ink.stroh.stfuok.core.port.inbound.ExportPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.testkit.TestAccounts
import ink.stroh.stfuok.testkit.orFail
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** spec/11 "data safety", DEC Q79-Q81: the export through the running app, from the database into a JSON file. */
class ExportIT {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theStoredDataIsExportedToAJsonFile() {
        val target = directory.resolve("export.json")

        val summary = SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")
            .use { context ->
                context.getBean(QueueRepository::class.java)
                    .add(QueueEntry(TestAccounts.A.id, FakeOutboundAdapters.TEMPLATE_OF_A.id, "/videos/exported.mp4"))
                context.getBean(ExportPort::class.java).exportAll(CallerContext.LOCAL_DESKTOP, ExportAll(target.toString())).orFail()
            }

        assertEquals(1, summary.queueEntries)
        assertTrue("\"videoFile\" : \"/videos/exported.mp4\"" in Files.readString(target))
    }
}
