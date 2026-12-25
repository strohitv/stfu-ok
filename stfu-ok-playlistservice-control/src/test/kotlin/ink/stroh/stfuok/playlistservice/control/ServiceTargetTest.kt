package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q314 (c): the window connects to the service the settings choose; a renewed key of another service is kept. */
class ServiceTargetTest {
    @TempDir
    lateinit var folder: Path

    private val stored = mutableMapOf<String, String>()
    private val key = OtherServiceKey {
        object : PasswordEntries {
            override fun get(service: String, account: String) = stored[account]
            override fun set(service: String, account: String, password: String) { stored[account] = password }
            override fun delete(service: String, account: String) { stored.remove(account) }
        }
    }

    @Test
    fun anotherServiceConnectsWithItsAddressStoredKeyAndCertificateAndKeepsARenewedKey() {
        val settings = ControlSettings(service = ServiceMode.OTHER, otherAddress = "playlists.example.org", otherFingerprint = "AB:CD")
        key.save("old-key")
        val target = ServiceTarget.of(settings, folder, key)

        val connection = target.connection()
        target.keyRenewed("new-key")

        assertEquals(Result.success(PlaylistServiceConnection("playlists.example.org", "old-key", "AB:CD")), connection)
        assertEquals("new-key", stored[OtherServiceKey.ACCOUNT])
    }

    @Test
    fun theLocalServiceIsReadFromItsFolderAndARenewedKeyNeedsNoStoring() {
        Files.writeString(folder.resolve("access-key"), "local-key")
        val target = ServiceTarget.of(ControlSettings(serviceFolder = folder), folder.resolve("unused"), key)

        val connection = target.connection()
        target.keyRenewed("renewed")

        assertEquals(Result.success(PlaylistServiceConnection("localhost:45892", "local-key", null)), connection)
        assertEquals(emptyMap(), stored)
    }

    @Test
    fun theSettingsKeepTheChoiceAddressAndCertificate() {
        val settings = ControlSettings(service = ServiceMode.OTHER, otherAddress = "playlists.example.org", otherFingerprint = "AB:CD")

        ControlSettingsFile(folder).save(settings)

        assertEquals(settings, ControlSettingsFile(folder).load())
    }
}
