package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.testkit.EndActionSettingsRepositoryContract
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

/** DEC I2: the end action settings on app_setting, keys "endAction.*", on both vendors. */
abstract class JdbcEndActionSettingsRepositoryContract : EndActionSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    private val log = RecordingLogger()

    override fun createRepository(): EndActionSettingsRepository = JdbcEndActionSettingsRepository(Database(dataSource), log)

    private fun store(key: String, value: String) =
        JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)").params(key, value).update()

    /** DEC Q78: a switch that is neither true nor false gives the default and a warning. */
    @Test
    fun anInvalidStoredSwitchGivesTheDefaultAndAWarningNamingTheKey() {
        store("endAction.closeAppWhenScriptStarts", "ja")

        val loaded = createRepository().load()

        assertEquals(EndActionSettings(), loaded)
        assertEquals(listOf("WARNING Invalid stored setting endAction.closeAppWhenScriptStarts; using its default"), log.entries)
    }
}
