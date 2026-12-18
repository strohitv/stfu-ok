package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.StfuOkApplication
import ink.stroh.stfuok.adapter.desktop.DesktopTexts
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.updater.ResourceReleaseNotes
import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import java.nio.file.Path
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X3, Q241, Q243: the stored language chooses the texts of the app at the next start. */
class LanguageStartupIT {

    @TempDir
    lateinit var directory: Path

    private val desktopBefore = DesktopTexts.language

    @AfterEach
    fun restore() {
        DesktopTexts.language = desktopBefore
    }

    private fun start(): ConfigurableApplicationContext =
        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfu.database.file=${directory.resolve("stfu.db")}")

    @Test
    fun aStoredEnglishStartsTheAppInEnglish() {
        start().use { it.getBean(UiSettingsRepository::class.java).save(UiSettings("en")) }

        val texts = start().use { context ->
            listOf(
                context.getBean(UiMessages::class.java).text("menu.file"),
                context.getBean(ResourceReleaseNotes::class.java).language,
                DesktopTexts.language.language,
            )
        }

        assertEquals(listOf("File", "en", "en"), texts)
    }
}
