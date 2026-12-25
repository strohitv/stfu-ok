package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.ossecrets.SecretStoreException
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q314 (c): the access key of another service lives in the OS credential store, never in control.properties. */
class OtherServiceKeyTest {
    @TempDir
    lateinit var folder: Path

    private val stored = mutableMapOf<Pair<String, String>, String>()
    private val entries = object : PasswordEntries {
        override fun get(service: String, account: String) = stored[service to account]
        override fun set(service: String, account: String, password: String) { stored[service to account] = password }
        override fun delete(service: String, account: String) { stored.remove(service to account) }
    }

    @Test
    fun theKeyGoesToTheCredentialStoreAndNotIntoTheSettingsFile() {
        val key = OtherServiceKey { entries }

        key.save("secret-key")
        ControlSettingsFile(folder).save(ControlSettings(language = "de"))

        assertEquals("secret-key", key.load().getOrThrow())
        assertEquals(mapOf(("stfu-ok-playlistservice-control" to "other-service-access-key") to "secret-key"), stored)
        assertEquals(false, "secret-key" in Files.readString(folder.resolve("control.properties")))
    }

    @Test
    fun aMissingStoreIsReportedWithItsReason() {
        val key = OtherServiceKey { throw SecretStoreException("no Secret Service") }

        assertEquals("no Secret Service", key.load().exceptionOrNull()?.message)
        assertEquals("no Secret Service", key.save("k").exceptionOrNull()?.message)
    }
}
