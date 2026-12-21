package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import ink.stroh.stfuok.testkit.RecordingLogger
import ink.stroh.stfuok.testkit.TemplateSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

abstract class JdbcTemplateSettingsRepositoryContract : TemplateSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    private val log = RecordingLogger()

    override fun createRepository(): TemplateSettingsRepository = JdbcTemplateSettingsRepository(Database(dataSource), log)

    private fun store(key: String, value: String) =
        JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)").params(key, value).update()

    @Test
    fun theValueIsStoredUnderItsKey() {
        createRepository().save(TemplateSettings(madeForKidsDefault = true))

        val stored = JdbcClient.create(dataSource).sql("SELECT setting_value FROM app_setting WHERE setting_key = 'templates.madeForKidsDefault'")
            .query(String::class.java).list()
        assertEquals(listOf("true"), stored)
    }

    /** DEC Q78, P3: a hand-edited value that is not true or false gives the default and a warning. */
    @Test
    fun anInvalidStoredValueGivesTheDefaultAndAWarningNamingTheKey() {
        store("templates.madeForKidsDefault", "yes")

        val loaded = createRepository().load()

        assertEquals(TemplateSettings(), loaded)
        assertEquals(listOf("WARNING Invalid stored setting templates.madeForKidsDefault; using its default"), log.entries)
    }
}
