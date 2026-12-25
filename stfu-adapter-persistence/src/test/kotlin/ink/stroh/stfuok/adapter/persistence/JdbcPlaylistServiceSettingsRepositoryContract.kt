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

    /** DEC Q78: a port that is no number from 1 to 65535 gives the default and a warning. */
    @Test
    fun anInvalidStoredPortGivesTheDefaultAndAWarningNamingTheKey() {
        store("playlistService.port", "0")
        store("playlistService.host", "playlists.local")

        val loaded = createRepository().load()

        assertEquals(PlaylistServiceSettings(host = "playlists.local"), loaded)
        assertEquals(listOf("WARNING Invalid stored setting playlistService.port; using its default"), log.entries)
    }

    /** PS7b P2: an empty stored fingerprint means no remembered certificate. */
    @Test
    fun anEmptyStoredFingerprintReadsAsNone() {
        store("playlistService.address", "playlists.local")
        store("playlistService.trustedFingerprint", "")

        assertEquals(PlaylistServiceSettings(address = "playlists.local"), createRepository().load())
    }
}
