package ink.stroh.stfuok.adapter.ui.keys

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB2 test 7, DEC Q339 a: how a menu writes a shortcut. */
class MenuKeysTest {
    private fun keys(language: String, os: String) = MenuKeys(UiMessages.load(UiLanguage(language), UiMessages.BASE_NAME).bundle, os)
    private val strgE = KeyCodeCombination(KeyCode.E, KeyCombination.SHORTCUT_DOWN)
    private val keys = listOf(strgE, KeyCodeCombination(KeyCode.DELETE), KeyCodeCombination(KeyCode.ESCAPE), KeyCodeCombination(KeyCode.F7), KeyCodeCombination(KeyCode.PAGE_DOWN, KeyCombination.SHORTCUT_DOWN))

    @Test
    fun windowsAndLinuxWriteTheKeysInTheLanguageOfTheUi() {
        val german = keys("de", "Linux").let { names -> keys.map { names.named(it).displayText } }
        val english = keys("en", "Windows 11").let { names -> keys.map { names.named(it).displayText } }

        assertEquals(listOf("Strg+E", "Entf", "Esc", "F7", "Strg+Bild ab"), german)
        assertEquals(listOf("Ctrl+E", "Del", "Esc", "F7", "Ctrl+Page Down"), english)
    }

    @Test
    fun macOsKeepsTheSymbolsOfJavaFx() {
        val names = keys("de", "Mac OS X")

        assertEquals(keys.map { it.displayText }, keys.map { names.named(it).displayText })
    }

    @Test
    fun aNamedKeyStaysTheSameKey() {
        val named = keys("de", "Linux").named(strgE)

        assertEquals("Shortcut+E", named.name)
        assertEquals(true, named.match(javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", KeyCode.E, false, !mac, false, mac)))
        assertEquals(false, named.match(javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", KeyCode.F, false, !mac, false, mac)))
        assertEquals(false, named == keys("de", "Linux").named(KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN)))
    }

    private val mac = System.getProperty("os.name").startsWith("Mac")
}
