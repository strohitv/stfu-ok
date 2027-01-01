package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.testkit.CredentialStoreContract
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EncryptedFileCredentialStoreTest : CredentialStoreContract() {

    @TempDir
    lateinit var folder: Path

    private val file get() = folder.resolve("credentials.enc")

    private val thisMachine = MachineIdentity("4c4c4544-0042-3510-8051-b4c04f4e3332", "marco")

    private val clock = Clock.fixed(Instant.parse("2026-12-10T08:15:30Z"), ZoneOffset.UTC)
    private val log = RecordingLogger()

    override fun createStore() = store(thisMachine)

    private fun store(identity: MachineIdentity) = EncryptedFileCredentialStore(file, { identity }, clock, log)

    @Test
    fun aNewStoreOnTheSameFileReadsWhatWasSaved() {
        val first = createStore()
        first.save(oauthOfA, "token-of-a")
        first.save(globalPassword, "global")
        first.save(CredentialKey(accountB, "mail"), "mail-of-b")
        first.delete(CredentialKey(accountB, "mail"))

        val second = createStore()

        assertEquals("token-of-a", second.load(oauthOfA))
        assertEquals("global", second.load(globalPassword))
        assertNull(second.load(CredentialKey(accountB, "mail")))
    }

    /** RN3 test 15 (DEC "Answers to the RN1 questions", Q399 b): the file's mark is STFUOKC1. */
    @Test
    fun aNewFileStartsWithItsMarkAndReadsBack() {
        createStore().save(oauthOfA, "token-of-a")

        assertEquals("STFUOKC1", String(Files.readAllBytes(file).copyOf(8), Charsets.US_ASCII))
        assertEquals("token-of-a", createStore().load(oauthOfA))
    }

    @Test
    fun theFileHoldsNeitherTheSecretNorTheKeyInPlainText() {
        createStore().save(oauthOfA, "plain-token-of-a")

        val content = String(Files.readAllBytes(file), Charsets.ISO_8859_1)

        listOf("plain-token-of-a", "google-oauth", accountA.value, thisMachine.machineId).forEach {
            assertFalse(it in content, it)
        }
    }

    @Test
    fun aFileOfAnotherMachineOrUserIsSetAsideAndTheStoreStartsEmpty() {
        store(MachineIdentity("other-machine", "marco")).save(oauthOfA, "token-elsewhere")
        val original = Files.readAllBytes(file)

        val store = createStore()

        assertNull(store.load(oauthOfA))
        val setAside = folder.resolve("credentials.enc.unreadable-20261210T081530Z")
        assertEquals(original.toList(), Files.readAllBytes(setAside).toList())
        assertFalse(Files.exists(file))
        assertEquals(
            listOf("WARNING The credential file $file cannot be decrypted (another machine or user, or damaged); " +
                "it was renamed to $setAside and the store starts empty."),
            log.entries,
        )
        store.save(oauthOfA, "token-here")
        assertEquals("token-here", createStore().load(oauthOfA))
    }

    @Test
    fun aDamagedOrForeignFileIsSetAsideToo() {
        createStore().save(oauthOfA, "token-of-a")
        val sealed = Files.readAllBytes(file)
        val damaged = sealed.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
        val setAside = folder.resolve("credentials.enc.unreadable-20261210T081530Z")

        listOf(damaged, sealed.copyOf(20), "abc".toByteArray(), ByteArray(0)).forEach { content ->
            Files.write(file, content)

            assertNull(createStore().load(oauthOfA))
            assertEquals(content.toList(), Files.readAllBytes(setAside).toList())
            Files.delete(setAside)
        }
    }

    /** RN3 test 16 (Q399 b): a file with the old mark STFUCRD1 cannot be read; it is set aside as any unreadable file. */
    @Test
    fun aFileWithTheOldMarkIsSetAside() {
        createStore().save(oauthOfA, "token-of-a")
        val old = Files.readAllBytes(file).also { "STFUCRD1".toByteArray(Charsets.US_ASCII).copyInto(it) }
        Files.write(file, old)

        assertNull(createStore().load(oauthOfA))
        assertEquals(old.toList(), Files.readAllBytes(folder.resolve("credentials.enc.unreadable-20261210T081530Z")).toList())
        assertEquals(1, log.entries.size)
    }

    /** DEC Q90: only the owner may read the file where the file system has POSIX permissions (not on Windows). */
    @Test
    fun onlyTheOwnerMayReadOrWriteTheFileAndNoTemporaryFileIsLeft() {
        createStore().save(oauthOfA, "token-of-a")

        if (folder.fileSystem.supportedFileAttributeViews().contains("posix")) {
            assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), Files.getPosixFilePermissions(file))
        }
        assertEquals(listOf("credentials.enc"), Files.list(folder).use { files -> files.map { it.fileName.toString() }.toList() })
    }

    /** The OS store reads and deletes in the file too (DEC Q91); a missing file needs no machine id. */
    @Test
    fun theMachineIdIsNeededOnlyWhenTheFileIsReadOrWritten() {
        val store = EncryptedFileCredentialStore(file, { throw CredentialStoreException("No machine id found on Linux") }, clock, log)

        assertNull(store.load(oauthOfA))
        store.delete(oauthOfA)
        store.deleteAll(accountA)
        val failure = assertFailsWith<CredentialStoreException> { store.save(oauthOfA, "token-of-a") }

        assertEquals("No machine id found on Linux", failure.message)
        assertNull(store.load(oauthOfA))
        assertFalse(Files.exists(file))
    }

    @Test
    fun aFileThatCannotBeWrittenFailsWithItsPath() {
        val blocked = Files.writeString(folder.resolve("not-a-folder"), "").resolve("credentials.enc")
        val store = EncryptedFileCredentialStore(blocked, { thisMachine }, clock, log)

        val failure = assertFailsWith<CredentialStoreException> { store.save(oauthOfA, "token-of-a") }

        assertEquals("The credential file $blocked cannot be written", failure.message)
        assertNull(store.load(oauthOfA))
    }

    @Test
    fun aFileThatCannotBeReadFailsWithItsPathAndIsKept() {
        Files.createDirectory(file)

        val failure = assertFailsWith<CredentialStoreException> { createStore().load(oauthOfA) }

        assertEquals("The credential file $file cannot be read", failure.message)
        assertTrue(Files.isDirectory(file))
    }
}
