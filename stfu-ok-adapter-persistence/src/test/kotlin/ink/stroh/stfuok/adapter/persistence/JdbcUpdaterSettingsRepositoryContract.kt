package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import ink.stroh.stfuok.testkit.UpdaterSettingsRepositoryContract
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

abstract class JdbcUpdaterSettingsRepositoryContract : UpdaterSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    private val log = RecordingLogger()

    override fun createRepository(): UpdaterSettingsRepository = JdbcUpdaterSettingsRepository(Database(dataSource), log)

    private fun store(key: String, value: String) =
        JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)").params(key, value).update()

    /** DEC Q78: a switch that is neither true nor false gives the default and a warning. */
    @Test
    fun anInvalidStoredSwitchGivesTheDefaultAndAWarningNamingTheKey() {
        store("updater.showReleaseNotes", "yes")

        val loaded = createRepository().load()

        assertEquals(UpdaterSettings(), loaded)
        assertEquals(listOf("WARNING Invalid stored setting updater.showReleaseNotes; using its default"), log.entries)
    }
}
