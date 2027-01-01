package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.testkit.TestAccounts
import ink.stroh.stfuok.testkit.orFail
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "persistence checks": data survives a restart, so no in-memory fallback slipped in. */
class DatabaseRestartIT {

    @TempDir
    lateinit var directory: Path

    private fun start(): ConfigurableApplicationContext =
        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")

    @Test
    fun aQueuedVideoIsStillThereAfterARestart() {
        val added = start().use { context ->
            context.getBean(QueueRepository::class.java).add(QueueEntry(TestAccounts.A.id, FakeOutboundAdapters.TEMPLATE_OF_A.id, "/videos/kept.mp4"))
        }

        val found = start().use { context -> context.getBean(QueueRepository::class.java).find(added.id) }

        assertEquals(added, found)
    }

    /** DEC Q77: the three settings groups are stored in the database too. */
    @Test
    fun storedSettingsAreStillThereAfterARestart() {
        val autoUploader = AutoUploaderSettings(stabilityPeriod = Duration.ofSeconds(9), safetyRescanInterval = null)
        val updater = UpdaterSettings(showReleaseNotes = false, includePreReleases = true, lastStartedVersion = "0.9.0")
        val playlistService = PlaylistServiceSettings(enabled = true, address = "playlists.local:8443", trustedFingerprint = "AB:CD")
        start().use { context ->
            context.getBean(AutoUploaderSettingsRepository::class.java).save(autoUploader)
            context.getBean(UpdaterSettingsRepository::class.java).save(updater)
            context.getBean(PlaylistServiceSettingsRepository::class.java).save(playlistService)
        }

        val loaded = start().use { context ->
            listOf(
                context.getBean(AutoUploaderSettingsRepository::class.java).load(),
                context.getBean(UpdaterSettingsRepository::class.java).load(),
                context.getBean(PlaylistServiceSettingsRepository::class.java).load(),
            )
        }

        assertEquals(listOf(autoUploader, updater, playlistService), loaded)
    }

    /** DEC Q149, P1: what the settings dialog saves through the SettingsPort is read again after a restart. */
    @Test
    fun settingsSavedThroughTheSettingsPortAreStillThereAfterARestart() {
        val edit = EditSettings(Duration.ofSeconds(20), null, Duration.ofSeconds(3), "*.part", madeForKidsDefault = true)
        start().use { context -> context.getBean(SettingsPort::class.java).saveSettings(CallerContext.LOCAL_DESKTOP, edit).orFail() }

        val loaded = start().use { context -> context.getBean(SettingsPort::class.java).settings(CallerContext.LOCAL_DESKTOP).orFail() }

        assertEquals(SettingsView(Duration.ofSeconds(20), null, Duration.ofSeconds(3), "*.part", madeForKidsDefault = true), loaded)
    }
}
