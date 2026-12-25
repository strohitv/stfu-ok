package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import ink.stroh.stfuok.testkit.PlaylistServiceSettingsRepositoryContract
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertEquals

abstract class JdbcPlaylistServiceSettingsRepositoryContract : PlaylistServiceSettingsRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.migrated() }

    @AfterEach
    fun close() = dataSource.close()

    private val log = RecordingLogger()

    override fun createRepository(): PlaylistServiceSettingsRepository = JdbcPlaylistServiceSettingsRepository(Database(dataSource), log)

    private fun store(key: String, value: String) =
        JdbcClient.create(dataSource).sql("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)").params(key, value).update()

    /** PS7b P2: an empty stored fingerprint means no remembered certificate. */
    @Test
    fun anEmptyStoredFingerprintReadsAsNone() {
        store("playlistService.address", "playlists.local")
        store("playlistService.trustedFingerprint", "")

        assertEquals(PlaylistServiceSettings(address = "playlists.local"), createRepository().load())
    }
}
