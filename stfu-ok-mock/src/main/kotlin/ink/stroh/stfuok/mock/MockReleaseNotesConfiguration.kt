package ink.stroh.stfuok.mock

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.updater.InstalledNotesPages
import ink.stroh.stfuok.adapter.updater.ResourceReleaseNotes
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary

/**
 * AC7 P9: the mock's sample release notes (mock-release-notes/, every element the notes can have), for the Windows
 * check of "Neue Funktionen"; their page is their file in the repository. Never part of a release.
 */
@Configuration(proxyBeanMethods = false)
class MockReleaseNotesConfiguration {
    @Bean
    @Primary
    fun mockReleaseNotes(
        messages: UiMessages,
        @Value("\${stfuok.updater.repository:strohitv/stfu-ok}") repository: String,
        @Value("\${stfuok.version}") version: String,
    ): InstalledReleaseNotes = ResourceReleaseNotes(
        { messages.locale.language }, "mock-release-notes/",
        InstalledNotesPages(repository, version, "stfu-ok-mock/src/main/resources/mock-release-notes/"),
    )
}
