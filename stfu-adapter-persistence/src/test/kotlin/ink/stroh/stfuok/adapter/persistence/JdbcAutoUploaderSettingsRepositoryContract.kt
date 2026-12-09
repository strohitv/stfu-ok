package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.testkit.AutoUploaderSettingsRepositoryContract
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

abstract class JdbcAutoUploaderSettingsRepositoryContract : AutoUploaderSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    private val log = RecordingLogger()

    override fun createRepository(): AutoUploaderSettingsRepository = JdbcAutoUploaderSettingsRepository(Database(dataSource), log)

    private fun store(key: String, value: String) =
        JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)").params(key, value).update()

    /** DEC Q78: a hand-edited value below the minimum or not readable gives that field's default and a warning. */
    @Test
    fun anInvalidStoredValueGivesTheDefaultOfThatFieldAndAWarningNamingTheKey() {
        store("autoUploader.stabilityPeriod", "PT0.5S")
        store("autoUploader.pollingInterval", "soon")
        store("autoUploader.missesForPolling", "4")

        val loaded = createRepository().load()

        assertEquals(AutoUploaderSettings(missesForPolling = 4), loaded)
        assertEquals(
            listOf(
                "WARNING Invalid stored setting autoUploader.stabilityPeriod; using its default",
                "WARNING Invalid stored setting autoUploader.pollingInterval; using its default",
            ),
            log.entries,
        )
    }
}
