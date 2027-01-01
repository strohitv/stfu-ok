package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [TemplateSettingsRepository] implementation must fulfil (DEC P3). */
abstract class TemplateSettingsRepositoryContract {

    protected abstract fun createRepository(): TemplateSettingsRepository

    @Test
    fun theDefaultsAreLoadedUntilSomethingIsSaved() {
        assertEquals(TemplateSettings(madeForKidsDefault = false), createRepository().load())
    }

    @Test
    fun savedSettingsAreLoaded() {
        val repository = createRepository()

        repository.save(TemplateSettings(madeForKidsDefault = true))

        assertEquals(TemplateSettings(madeForKidsDefault = true), repository.load())
    }

    @Test
    fun aSecondSaveOverwritesTheFirst() {
        val repository = createRepository()

        repository.save(TemplateSettings(madeForKidsDefault = true))
        repository.save(TemplateSettings(madeForKidsDefault = false))

        assertEquals(TemplateSettings(madeForKidsDefault = false), repository.load())
    }
}
