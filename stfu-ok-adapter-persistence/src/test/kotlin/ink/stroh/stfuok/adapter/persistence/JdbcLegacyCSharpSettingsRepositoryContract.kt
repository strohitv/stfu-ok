package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.testkit.LegacyCSharpSettingsRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

abstract class JdbcLegacyCSharpSettingsRepositoryContract : LegacyCSharpSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    override fun createRepository(): LegacyCSharpSettingsRepository = JdbcLegacyCSharpSettingsRepository(Database(dataSource))

    /** CS3 P4: the folder is stored under the key legacyCSharp.folder. */
    @Test
    fun theFolderIsStoredUnderItsKey() {
        createRepository().save(LegacyCSharpSettings("""C:\Tools\stfu"""))

        val stored = JdbcClient.create(dataSource).sql("SELECT setting_value FROM app_setting WHERE setting_key = 'legacyCSharp.folder'")
            .query(String::class.java).list()
        assertEquals(listOf("""C:\Tools\stfu"""), stored)
    }
}
