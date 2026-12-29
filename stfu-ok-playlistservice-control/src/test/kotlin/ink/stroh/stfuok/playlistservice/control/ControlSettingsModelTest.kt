package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.WindowTexts
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The program's settings dialog (DEC Q314 c, Q316, Q317, Q320): filled from control.properties, saved back. */
class ControlSettingsModelTest {
    @TempDir
    lateinit var folder: Path

    private val direct = Executor { it.run() }
    private val stored = mutableMapOf<String, String>()
    private val key = OtherServiceKey {
        object : PasswordEntries {
            override fun get(service: String, account: String) = stored[account]
            override fun set(service: String, account: String, password: String) { stored[account] = password }
            override fun delete(service: String, account: String) { stored.remove(account) }
        }
    }
    private val texts = ControlTexts(Locale.GERMAN)
    private val file by lazy { ControlSettingsFile(folder) }
    private val saved = mutableListOf<ControlSettings>()
    private var autostartOn = false
    private val switched = mutableListOf<String>()
    private val autostart = object : Autostart {
        override fun isOn() = autostartOn
        override fun switchOn(command: List<String>) { switched += "on ${command.first()}"; autostartOn = true }
        override fun switchOff() { switched += "off"; autostartOn = false }
    }

    private fun model(command: List<String>? = listOf("/jdk/bin/java", "-jar", "c.jar")) = ControlSettingsModel(
        file, key, OtherServiceModel(texts, ErrorTexts(WindowTexts(Locale.GERMAN)), direct, direct) { FakePlaylistServiceClient() },
        autostart, command,
    ).apply { onSaved = { saved += it } }

    @Test
    fun theDialogShowsTheStoredSettingsAndSavesTheChangesWithATypedKeyOnly() {
        file.save(ControlSettings(serviceFolder = Path.of("/srv/ps"), language = "en", service = ServiceMode.OTHER, otherAddress = "a.example.org", otherFingerprint = "AB:CD"))
        key.save("old-key")
        val model = model().apply { load() }
        val shown = listOf(model.serviceFolder.get(), model.language.get(), model.other.get(), model.otherService.address.get(), model.otherService.fingerprint.get(), model.otherService.accessKey.get())

        model.serviceJar.set("/opt/service.jar")
        model.otherService.address.set("b.example.org")
        model.save()
        val keptKey = stored[OtherServiceKey.ACCOUNT]
        model.otherService.accessKey.set("new-key")
        model.save()

        assertEquals(listOf<Any?>(Path.of("/srv/ps").toString(), "en", true, "a.example.org", "AB:CD", ""), shown)
        val expected = ControlSettings(Path.of("/srv/ps"), "en", ServiceMode.OTHER, "b.example.org", null, Path.of("/opt/service.jar"))
        assertEquals(expected, file.load())
        assertEquals("old-key" to "new-key", keptKey to stored[OtherServiceKey.ACCOUNT])
        assertEquals(listOf(expected, expected), saved)
    }

    /** PS11 test 1 (DEC Q374): the checkbox shows the stored value and is saved with the other settings. */
    @Test
    fun theStartWithTheWindowIsShownAndSaved() {
        file.save(ControlSettings(startWithWindow = true))
        val model = model().apply { load() }
        val shown = model.startWithWindow.get()

        model.startWithWindow.set(false)
        model.save()

        assertEquals(true to false, shown to file.load().startWithWindow)
    }

    @Test
    fun emptyFieldsMeanTheDefaults() {
        val model = model().apply { load() }
        model.serviceFolder.set("  ")
        model.noTray.set(true)

        model.save()

        assertEquals(ControlSettings(noTray = true), file.load())
        assertEquals(false, model.other.get())
    }

    @Test
    fun startingWithTheLoginShowsTheSystemsStateAndChangesItOnlyWhenChanged() {
        autostartOn = true
        val model = model().apply { load() }
        val shown = model.startWithLogin.get()
        model.save()
        model.startWithLogin.set(false)
        model.save()
        model.startWithLogin.set(true)
        model.save()
        val withoutJar = model(command = null).apply { load() }

        assertEquals(true, shown)
        assertEquals(listOf("off", "on /jdk/bin/java"), switched)
        assertEquals(true to false, model.startWithLoginAvailable.get() to withoutJar.startWithLoginAvailable.get())
    }
}
