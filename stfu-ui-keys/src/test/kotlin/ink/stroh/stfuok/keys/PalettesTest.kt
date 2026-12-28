package ink.stroh.stfuok.keys

import javafx.beans.property.SimpleStringProperty
import javafx.collections.FXCollections
import javafx.scene.Scene
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC4 test 1, P1: the palette stylesheet is on every window's scene of a program, once, and follows a switch. */
class PalettesTest {
    @Test
    fun everyWindowGetsThePaletteAlsoOneOpenedLaterOrGivenASceneLater() {
        val sheets = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            val open = Stage().apply { scene = Scene(StackPane()) }
            windows += open
            Palettes.install(SimpleStringProperty("light.css"), windows)
            val later = Stage()
            windows += later
            later.scene = Scene(StackPane())
            val alert = Stage().apply { scene = Scene(StackPane()) }
            windows += alert
            listOf(open, later, alert).map { it.scene.stylesheets.toList() }
        }

        assertEquals(List(3) { listOf("light.css") }, sheets)
    }

    @Test
    fun aSwitchReplacesThePaletteInEveryScene() {
        val sheets = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            val stage = Stage().apply { scene = Scene(StackPane()).apply { stylesheets += "view.css" } }
            windows += stage
            val palette = SimpleStringProperty("light.css")
            Palettes.install(palette, windows)
            palette.set("high-contrast.css")
            stage.scene.stylesheets.toList()
        }

        assertEquals(listOf("view.css", "high-contrast.css"), sheets)
    }

    /** AC4 test 6, P3: Windows reports its high contrast; the palette follows it live; without the key it is light. */
    @Test
    fun theHighContrastPaletteFollowsTheSystemsReportLive() {
        val preferences = FXCollections.observableHashMap<String, Any>()
        val palette = Palettes.forSystem(preferences)
        val noKey = palette.value
        preferences["Windows.SPI.HighContrast"] = true
        val on = palette.value
        preferences["Windows.SPI.HighContrast"] = false

        assertEquals(listOf(Palettes.LIGHT, Palettes.HIGH_CONTRAST, Palettes.LIGHT), listOf(noKey, on, palette.value))
    }

    /** AC4 test 7, P3: the high contrast palette leaves Modena's colours to JavaFX's sheet and fills nothing. */
    @Test
    fun theHighContrastPaletteSetsOnlyTheAppsOwnColoursWithoutFills() {
        val rules = java.net.URI(Palettes.HIGH_CONTRAST).toURL().readText().replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .lines().map { it.trim() }.filter { it.contains(":") }
            .associate { it.substringBefore(":").trim() to it.substringAfter(":").trim().removeSuffix(";") }
        val fills = rules.filterKeys { it.endsWith("-background") || it.startsWith("-stfu-state-") }

        assertEquals(emptyMap(), rules.filterKeys { !it.startsWith("-stfu-") })
        assertEquals(emptyMap(), fills.filterValues { it != "transparent" })
        assertEquals(emptyMap(), rules.filterKeys { it !in fills }.filterValues { it != "-fx-text-background-color" })
    }

    /** AC4b test 4, P2 (DEC X11): the palette for every choice, Windows' high contrast and the system's light or dark. */
    @Test
    fun thePaletteForEveryChoiceAndSystemState() {
        val chosen = mutableListOf<String>()
        for (choice in Palettes.Choice.entries) for (windowsHighContrast in listOf(false, true)) for (scheme in listOf(javafx.application.ColorScheme.LIGHT, javafx.application.ColorScheme.DARK, null)) {
            val preferences = FXCollections.observableHashMap<String, Any>().apply { if (windowsHighContrast) put("Windows.SPI.HighContrast", true) }
            val palette = Palettes.forChoice(javafx.beans.property.SimpleObjectProperty(choice), preferences, javafx.beans.property.SimpleObjectProperty(scheme))
            chosen += "$choice ${if (windowsHighContrast) "hc" else "-"} $scheme: ${palette.value.substringAfterLast('/')}"
        }

        assertEquals(
            listOf(
                "SYSTEM - LIGHT: light.css", "SYSTEM - DARK: dark.css", "SYSTEM - null: light.css",
                "SYSTEM hc LIGHT: high-contrast.css", "SYSTEM hc DARK: high-contrast.css", "SYSTEM hc null: high-contrast.css",
                "LIGHT - LIGHT: light.css", "LIGHT - DARK: light.css", "LIGHT - null: light.css",
                "LIGHT hc LIGHT: high-contrast.css", "LIGHT hc DARK: high-contrast.css", "LIGHT hc null: high-contrast.css",
                "DARK - LIGHT: dark.css", "DARK - DARK: dark.css", "DARK - null: dark.css",
                "DARK hc LIGHT: high-contrast.css", "DARK hc DARK: high-contrast.css", "DARK hc null: high-contrast.css",
                "HIGH_CONTRAST - LIGHT: high-contrast-own.css", "HIGH_CONTRAST - DARK: high-contrast-own.css", "HIGH_CONTRAST - null: high-contrast-own.css",
                "HIGH_CONTRAST hc LIGHT: high-contrast.css", "HIGH_CONTRAST hc DARK: high-contrast.css", "HIGH_CONTRAST hc null: high-contrast.css",
            ),
            chosen,
        )
    }

    /** AC4b test 5: a new choice, the system going dark, Windows' high contrast going on: the palette follows each. */
    @Test
    fun thePaletteFollowsTheChoiceAndTheSystemLive() {
        val choice = javafx.beans.property.SimpleObjectProperty(Palettes.Choice.SYSTEM)
        val scheme = javafx.beans.property.SimpleObjectProperty(javafx.application.ColorScheme.LIGHT)
        val preferences = FXCollections.observableHashMap<String, Any>()
        val palette = Palettes.forChoice(choice, preferences, scheme)
        val seen = mutableListOf(palette.value)
        scheme.set(javafx.application.ColorScheme.DARK)
        seen += palette.value
        preferences["Windows.SPI.HighContrast"] = true
        seen += palette.value
        preferences["Windows.SPI.HighContrast"] = false
        choice.set(Palettes.Choice.LIGHT)
        seen += palette.value

        assertEquals(listOf("light.css", "dark.css", "high-contrast.css", "light.css"), seen.map { it.substringAfterLast('/') })
    }

    /** The rules of a palette file: name to value, comments left out. */
    private fun rules(palette: String): Map<String, String> =
        java.net.URI(palette).toURL().readText().replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .lines().map { it.trim() }.filter { it.contains(":") }
            .associate { it.substringBefore(":").trim() to it.substringAfter(":").trim().removeSuffix(";") }

    private val palettes = listOf(Palettes.LIGHT, Palettes.DARK, Palettes.HIGH_CONTRAST, Palettes.OWN_HIGH_CONTRAST)

    /** AC4b test 8: every palette names the same colours of the app, so none is missing after a switch. */
    @Test
    fun everyPaletteNamesTheSameColours() {
        val names = palettes.map { palette -> rules(palette).keys.filter { it.startsWith("-stfu-") }.toSortedSet() }

        assertEquals(List(palettes.size) { names.first() }, names)
    }

    /** AC4b test 7, P4: the own high contrast is black on white, gives the app's own colours no fill and black text. */
    @Test
    fun theOwnHighContrastIsBlackOnWhiteWithoutFills() {
        val rules = rules(Palettes.OWN_HIGH_CONTRAST)
        val own = rules.filterKeys { it.startsWith("-stfu-") }

        assertEquals(
            mapOf("-fx-base" to "#ffffff", "-fx-background" to "#ffffff", "-fx-control-inner-background" to "#ffffff", "-fx-dark-text-color" to "#000000",
                "-fx-text-box-border" to "#000000", "-fx-outer-border" to "#000000", "-fx-focus-color" to "#000000"),
            rules.filterKeys { it in setOf("-fx-base", "-fx-background", "-fx-control-inner-background", "-fx-dark-text-color", "-fx-text-box-border", "-fx-outer-border", "-fx-focus-color") },
        )
        assertEquals(emptyMap(), own.filterKeys { it.endsWith("-background") && it != "-stfu-code-background" || it.startsWith("-stfu-state-") }.filterValues { it != "transparent" })
        assertEquals(emptyMap(), own.filterKeys { it.startsWith("-stfu-code-") && it != "-stfu-code-background" || it == "-stfu-line-number" }.filterValues { it != "#000000" })
    }

    /** AC4b test 6, P3, P5: the script editor's text, highlighting and line numbers at least 4.5:1 in light, dark and the own high contrast. */
    @Test
    fun theScriptEditorsColoursHaveTheirContrastInEveryPalette() {
        val weak = listOf(Palettes.LIGHT, Palettes.DARK, Palettes.OWN_HIGH_CONTRAST).flatMap { palette ->
            val rules = rules(palette)
            fun colour(name: String) = javafx.scene.paint.Color.web(rules.getValue(name).takeUnless { it == "transparent" } ?: rules.getValue("-stfu-code-background"))
            val background = colour("-stfu-code-background")
            val lineBackground = colour("-stfu-line-number-background")
            val ratios = listOf("-stfu-code-text", "-stfu-code-keyword", "-stfu-code-string", "-stfu-code-comment", "-stfu-code-number")
                .map { it to AccessibilityAudit.contrast(colour(it), background) } +
                ("-stfu-line-number" to AccessibilityAudit.contrast(colour("-stfu-line-number"), lineBackground))
            ratios.filter { it.second < 4.5 }.map { "${palette.substringAfterLast('/')} ${it.first} %.1f:1".format(it.second) }
        }

        assertEquals(emptyList(), weak)
    }

    /**
     * CS6 P6 (DEC X12): the warning text of Legacy C# Support at least 4.5:1 against the window background in light,
     * dark and the own high contrast; the system's high contrast gives it the system's text colour.
     */
    @Test
    fun theWarningTextHasItsContrastInEveryPalette() {
        val backgrounds = mapOf(Palettes.LIGHT to "#f4f4f4", Palettes.DARK to "#2b2d30", Palettes.OWN_HIGH_CONTRAST to "#ffffff")
        val weak = backgrounds.mapNotNull { (palette, background) ->
            val text = javafx.scene.paint.Color.web(rules(palette).getValue("-stfu-warning-text"))
            val ratio = AccessibilityAudit.contrast(text, javafx.scene.paint.Color.web(background))
            "${palette.substringAfterLast('/')} %.1f:1".format(ratio).takeIf { ratio < 4.5 }
        }

        assertEquals(emptyList(), weak)
        assertEquals("-fx-text-background-color", rules(Palettes.HIGH_CONTRAST)["-stfu-warning-text"])
    }
}
