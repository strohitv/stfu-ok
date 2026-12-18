package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [UiSettingsRepository] must fulfil (DEC X3, Q241, Q242): the fake and the real adapters. */
abstract class UiSettingsRepositoryContract {

    protected abstract fun createRepository(): UiSettingsRepository

    /** No language until one is chosen (then the system language decides, Q241). */
    @Test
    fun noLanguageUntilOneIsSaved() {
        assertEquals(UiSettings(language = null), createRepository().load())
    }

    @Test
    fun aSavedLanguageIsLoadedAndCanBeChangedAgain() {
        val repository = createRepository()

        repository.save(UiSettings("en"))
        val english = repository.load()
        repository.save(UiSettings("de"))

        assertEquals(listOf(UiSettings("en"), UiSettings("de")), listOf(english, repository.load()))
    }
}
