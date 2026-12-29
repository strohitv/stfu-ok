package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q317: the program's settings in control.properties in its folder; defaults until something is saved. */
class ControlSettingsTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theSettingsAreStoredInControlPropertiesAndReadBack() {
        val file = ControlSettingsFile(folder)
        val defaults = file.load()
        val changed = ControlSettings(serviceFolder = Path.of("/srv/playlists"), language = "en", serviceJar = Path.of("/opt/service.jar"), noTray = true, noticesOff = true)

        file.save(changed)

        assertEquals(ControlSettings(serviceFolder = null, language = null), defaults)
        assertEquals(changed, ControlSettingsFile(folder).load())
        val stored = java.util.Properties().apply { Files.newBufferedReader(folder.resolve("control.properties")).use(::load) }
        assertEquals(Path.of("/srv/playlists").toString() to "en", stored.getProperty("service.folder") to stored.getProperty("language"))
    }

    /** AC4b test 3, P1 (DEC X11): "Darstellung" is kept in the file; an older file without it gives "Wie das System". */
    @Test
    fun theAppearanceIsKeptAndAnOldFileGivesTheSystems() {
        val file = ControlSettingsFile(folder)
        Files.writeString(folder.resolve("control.properties"), "language=de\n")
        val old = file.load().appearance

        file.save(ControlSettings(appearance = ink.stroh.stfuok.keys.Palettes.Choice.DARK))

        assertEquals(listOf(ink.stroh.stfuok.keys.Palettes.Choice.SYSTEM, ink.stroh.stfuok.keys.Palettes.Choice.DARK), listOf(old, file.load().appearance))
    }

    /** PS11 test 1 (DEC Q374): "Beim Öffnen des Fensters starten" is kept in the file; off when the key is missing. */
    @Test
    fun theStartWithTheWindowIsKeptAndOffByDefault() {
        val file = ControlSettingsFile(folder)
        Files.writeString(folder.resolve("control.properties"), "language=de\n")
        val old = file.load().startWithWindow

        file.save(ControlSettings(startWithWindow = true))

        assertEquals(listOf(false, true), listOf(old, file.load().startWithWindow))
    }
}
