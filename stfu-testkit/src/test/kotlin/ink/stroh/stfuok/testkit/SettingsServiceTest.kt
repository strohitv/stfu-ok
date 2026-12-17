package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.SettingsService
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q149-Q151, P1-P2: reading and saving the settings of the settings dialog. */
class SettingsServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val autoUploader = InMemoryAutoUploaderSettingsRepository()
    private val templates = InMemoryTemplateSettingsRepository()
    private val service = SettingsService(autoUploader, templates)

    @Test
    fun theDefaultsAreReadWhenNothingIsStored() {
        val expected = SettingsView(
            pollingInterval = Duration.ofSeconds(10),
            safetyRescanInterval = Duration.ofMinutes(10),
            stabilityPeriod = Duration.ofSeconds(5),
            ignoredFiles = "*.part;*.tmp;*.crdownload",
            madeForKidsDefault = false,
        )

        assertEquals(UseCaseResult.Success(expected), service.settings(caller))
    }

    @Test
    fun theStoredValuesAreRead() {
        autoUploader.save(
            AutoUploaderSettings(
                stabilityPeriod = Duration.ofSeconds(7),
                ignoredFiles = "*.part",
                pollingInterval = Duration.ofSeconds(30),
                safetyRescanInterval = null,
            ),
        )
        templates.save(TemplateSettings(madeForKidsDefault = true))

        val expected = SettingsView(Duration.ofSeconds(30), null, Duration.ofSeconds(7), "*.part", madeForKidsDefault = true)
        assertEquals(UseCaseResult.Success(expected), service.settings(caller))
    }
}
