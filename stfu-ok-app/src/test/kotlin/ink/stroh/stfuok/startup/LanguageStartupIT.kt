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
    private val componentsBefore = ink.stroh.stfuok.adapter.ui.i18n.UiBundle.current

    @AfterEach
    fun restore() {
        DesktopTexts.language = desktopBefore
        ink.stroh.stfuok.adapter.ui.i18n.UiBundle.current = componentsBefore
    }

    private fun start(): ConfigurableApplicationContext =
        SpringApplicationBuilder(StfuOkApplication::class.java, FakeOutboundAdapters::class.java)
            .web(WebApplicationType.NONE)
            .run("--stfuok.database.file=${directory.resolve("stfu-ok.db")}")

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

    /** DEC X5, Q246, Q247: saving English in the settings of a running German app switches its texts at once and stores it. */
    @Test
    fun savingEnglishSwitchesTheRunningApp() {
        start().use { it.getBean(UiSettingsRepository::class.java).save(UiSettings("de")) }

        val (texts, stored) = start().use { context ->
            val messages = context.getBean(UiMessages::class.java)
            val now = java.util.concurrent.Executor { it.run() }
            val settings = ink.stroh.stfuok.adapter.ui.settings.SettingsModel(
                context.getBean(ink.stroh.stfuok.core.port.inbound.SettingsPort::class.java),
                context.getBean(ink.stroh.stfuok.core.port.inbound.UpdatePort::class.java),
                context.getBean(ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort::class.java),
                messages, now, now,
            )
            settings.open()
            settings.language.set("en")
            settings.save()
            listOf(
                messages.text("menu.file"),
                context.getBean(ResourceReleaseNotes::class.java).language,
                DesktopTexts.language.language,
            ) to context.getBean(UiSettingsRepository::class.java).load().language
        }

        assertEquals(listOf("File", "en", "en") to "en", texts to stored)
    }
}
