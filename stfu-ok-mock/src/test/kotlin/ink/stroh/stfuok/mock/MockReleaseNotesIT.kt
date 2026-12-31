package ink.stroh.stfuok.mock

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** AC7 test 26 (P9): "Neue Funktionen" in the mock shows its sample notes, and their page is the file on main. */
@SpringBootTest(classes = [StfuOkMockApplication::class])
class MockReleaseNotesIT {
    @Autowired
    lateinit var updates: UpdatePort

    @Autowired
    lateinit var messages: ink.stroh.stfuok.adapter.ui.i18n.UiMessages

    @Test
    fun theMockShowsItsSampleNotesWithTheirPageOnMain() {
        val notes = assertIs<UseCaseResult.Success<ink.stroh.stfuok.core.domain.ReleaseNotes?>>(updates.releaseNotes(CallerContext.LOCAL_DESKTOP)).value

        // In the app's language: English where the system is, else German.
        val language = if (messages.locale.language == "en") "en" else "de"
        val heading = mapOf("de" to "# Beispiel-Versionshinweise (Mock)", "en" to "# Sample release notes (Mock)").getValue(language)
        assertEquals(heading, notes?.text?.lines()?.first())
        assertEquals("https://github.com/strohitv/stfu-ok/blob/main/stfu-ok-mock/src/main/resources/mock-release-notes/release-notes-$language.md", notes?.page)
    }
}
