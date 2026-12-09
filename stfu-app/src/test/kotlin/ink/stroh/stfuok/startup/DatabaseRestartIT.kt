package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "persistence checks": data survives a restart, so no in-memory fallback slipped in. */
class DatabaseRestartIT {

    @TempDir
    lateinit var directory: Path

    private fun start(): ConfigurableApplicationContext =
        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfu.database.file=${directory.resolve("stfu.db")}")

    @Test
    fun aQueuedVideoIsStillThereAfterARestart() {
        val added = start().use { context ->
            context.getBean(QueueRepository::class.java).add(QueueEntry(TestAccounts.A.id, FakeOutboundAdapters.TEMPLATE_OF_A.id, "/videos/kept.mp4"))
        }

        val found = start().use { context -> context.getBean(QueueRepository::class.java).find(added.id) }

        assertEquals(added, found)
    }
}
