package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [PlaylistServiceSettingsRepository] implementation must fulfil (DEC Q77). */
abstract class PlaylistServiceSettingsRepositoryContract {

    protected abstract fun createRepository(): PlaylistServiceSettingsRepository

    @Test
    fun theDefaultsAreLoadedUntilSomethingIsSaved() {
        assertEquals(PlaylistServiceSettings(), createRepository().load())
    }

    @Test
    fun savedSettingsAreLoaded() {
        val repository = createRepository()
        val settings = PlaylistServiceSettings(enabled = true, host = "playlists.local", port = 8443, user = "marco")

        repository.save(settings)

        assertEquals(settings, repository.load())
    }
}
