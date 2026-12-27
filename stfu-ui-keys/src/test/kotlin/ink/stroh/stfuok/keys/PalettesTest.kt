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
}
