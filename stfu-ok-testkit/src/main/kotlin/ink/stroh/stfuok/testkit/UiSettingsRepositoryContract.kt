package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Appearance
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

    /** KB4 P7 (DEC Q271 a): "Kein Tray-Symbol sichtbar" is off until it is saved, and is kept with the language. */
    @Test
    fun noVisibleTrayIsOffUntilSavedAndKeptWithTheLanguage() {
        val repository = createRepository()
        val before = repository.load().noVisibleTray

        repository.save(UiSettings("de", noVisibleTray = true))
        val on = repository.load()
        repository.save(UiSettings("de", noVisibleTray = false))

        assertEquals(listOf(false, true, false), listOf(before, on.noVisibleTray, repository.load().noVisibleTray))
        assertEquals("de", on.language)
    }

    /** AC4b test 1, P1 (DEC X11): "Darstellung" is "Wie das System" until saved, and is kept with the other settings. */
    @Test
    fun theAppearanceIsTheSystemsUntilSavedAndKeptWithTheOthers() {
        val repository = createRepository()
        val before = repository.load().appearance

        repository.save(UiSettings("de", noVisibleTray = true, appearance = Appearance.DARK))
        val dark = repository.load()
        repository.save(dark.copy(appearance = Appearance.HIGH_CONTRAST))

        assertEquals(listOf(Appearance.SYSTEM, Appearance.DARK, Appearance.HIGH_CONTRAST), listOf(before, dark.appearance, repository.load().appearance))
        assertEquals(UiSettings("de", noVisibleTray = true, appearance = Appearance.DARK), dark)
    }
}
