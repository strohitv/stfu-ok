package ink.stroh.stfuok.playlistservice.app.access

import ink.stroh.stfuok.playlistservice.adapter.credentials.OwnerOnlyFiles
import ink.stroh.stfuok.playlistservice.app.start.ServiceStartException
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS5 tests 16 and 18 (P7, DEC Q278): the access key in its owner-only file. */
class AccessKeyTest {
    @TempDir
    lateinit var folder: Path

    private val file: Path get() = folder.resolve("access-key")

    @Test
    fun `the first start creates a random owner-only key of 32 bytes`() {
        val key = AccessKey.open(folder)

        val text = Files.readString(file).trim()
        assertEquals(32, Base64.getUrlDecoder().decode(text).size)
        assertTrue(key.matches(text))
        assertFalse(OwnerOnlyFiles.restrict(file), "the key file was not owner-only")
    }

    @Test
    fun `a later start reads the same key and a wrong or missing key does not match`() {
        val first = Files.readString(AccessKey.open(folder).let { file }).trim()

        val again = AccessKey.open(folder)

        assertTrue(again.matches(first))
        assertFalse(again.matches(first.dropLast(1) + if (first.last() == 'A') 'B' else 'A'))
        assertFalse(again.matches(""))
        assertFalse(again.matches(null))
    }

    @Test
    fun `an access key file that cannot be read refuses the start naming the file`() {
        Files.createDirectories(file)

        val message = assertFailsWith<ServiceStartException> { AccessKey.open(folder) }.message.orEmpty()

        assertTrue("$file" in message, message)
    }

    @Test
    fun `a renewed key replaces the old one at once and in the file`() {
        val key = AccessKey.open(folder)
        val old = Files.readString(file).trim()

        val renewed = key.renew()

        assertFalse(key.matches(old))
        assertTrue(key.matches(renewed))
        assertEquals(renewed, Files.readString(file).trim())
        assertFalse(OwnerOnlyFiles.restrict(file), "the key file was not owner-only")
    }

    @Test
    fun `the key never appears in toString`() {
        val key = AccessKey.open(folder)

        assertFalse(Files.readString(file).trim() in key.toString())
    }

}
