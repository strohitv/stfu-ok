package ink.stroh.stfuok.adapter.ui.i18n

import org.junit.jupiter.api.AfterEach
import kotlin.test.Test
import kotlin.test.assertEquals

/** Components that FXML makes without arguments use the app's texts, also after a switch (DEC X5, Q246). */
class UiBundleTest {
    private val before = UiBundle.current

    @AfterEach
    fun restore() {
        UiBundle.current = before
    }

    @Test
    fun theComponentsFollowTheAppsTexts() {
        val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
        UiBundle.follow(messages)
        val german = UiBundle.current.getString("menu.file")

        messages.switchTo(UiLanguage("en"))

        assertEquals(listOf("Datei", "File"), listOf(german, UiBundle.current.getString("menu.file")))
    }
}
