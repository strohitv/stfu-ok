package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import java.time.Duration
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [AutoUploaderSettingsRepository] implementation must fulfil (DEC Q77). */
abstract class AutoUploaderSettingsRepositoryContract {

    protected abstract fun createRepository(): AutoUploaderSettingsRepository

    @Test
    fun theDefaultsAreLoadedUntilSomethingIsSaved() {
        assertEquals(AutoUploaderSettings(), createRepository().load())
    }

    @Test
    fun savedSettingsAreLoaded() {
        val repository = createRepository()
        val settings = AutoUploaderSettings(
            stabilityPeriod = Duration.ofSeconds(7),
            ignoredFiles = "*.part",
            pollingInterval = Duration.ofSeconds(30),
            safetyRescanInterval = Duration.ofMinutes(15),
            missesForPolling = 5,
            missWindow = Duration.ofHours(2),
        )

        repository.save(settings)

        assertEquals(settings, repository.load())
    }

    /** "No safety rescan" is a choice of its own and must survive (DEC Q31b). */
    @Test
    fun switchingTheSafetyRescanOffIsKept() {
        val repository = createRepository()
        val settings = AutoUploaderSettings(safetyRescanInterval = null)

        repository.save(settings)

        assertEquals(settings, repository.load())
    }
}
