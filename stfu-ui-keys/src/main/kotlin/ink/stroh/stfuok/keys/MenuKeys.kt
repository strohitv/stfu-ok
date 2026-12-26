package ink.stroh.stfuok.keys

import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.input.KeyEvent
import java.util.Locale
import java.util.ResourceBundle

/**
 * How a menu writes a shortcut (DEC Q339 a): on Windows and Linux with the key names of the UI's language ("Strg+E",
 * "Entf" in German), on macOS with JavaFX's symbols. The key itself does not change.
 */
class MenuKeys(locale: Locale, os: String) {
    /** This module's key names; the German base unless the language has its own file (no fallback to the JVM's language). */
    private val texts: ResourceBundle =
        ResourceBundle.getBundle("i18n/keys", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))

    /** macOS: JavaFX's symbols, and the keys of `shortcutMac` (WindowKeys). */
    val mac = os.startsWith("Mac")

    /** The menu's keys have at most the Shortcut modifier; any other key keeps JavaFX's text. */
    fun named(key: KeyCombination): KeyCombination {
        if (mac || key !is KeyCodeCombination || listOf(key.control, key.alt, key.shift, key.meta).any { it != KeyCombination.ModifierValue.UP }) return key
        val shortcut = if (key.shortcut == KeyCombination.ModifierValue.DOWN) texts.getString("key.shortcut") + "+" else ""
        return NamedKey(key, shortcut + name(key.code))
    }

    private fun name(code: KeyCode): String = "key.${code.name}".let { if (texts.containsKey(it)) texts.getString(it) else code.getName() }

    /** [key] with its own [text] for the menu; equal only to the same key with any text. */
    private class NamedKey(private val key: KeyCodeCombination, private val text: String) :
        KeyCombination(key.shift, key.control, key.alt, key.meta, key.shortcut) {
        override fun match(event: KeyEvent) = key.match(event)
        override fun getName(): String = key.name
        override fun getDisplayText() = text
        override fun equals(other: Any?) = other is NamedKey && other.key == key
        override fun hashCode() = key.hashCode()
        override fun toString() = key.toString()
    }
}
