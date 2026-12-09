package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [UpdaterSettingsRepository] implementation must fulfil (the fake and the real adapters). */
abstract class UpdaterSettingsRepositoryContract {

    protected abstract fun createRepository(): UpdaterSettingsRepository

    @Test
    fun theDefaultsAreLoadedUntilSomethingIsSaved() {
        assertEquals(UpdaterSettings(showReleaseNotes = true, includePreReleases = false, lastStartedVersion = null), createRepository().load())
    }

    @Test
    fun savedSettingsAreLoaded() {
        val repository = createRepository()
        val settings = UpdaterSettings(showReleaseNotes = false, includePreReleases = true, lastStartedVersion = "0.8.0")

        repository.save(settings)

        assertEquals(settings, repository.load())
    }
}
