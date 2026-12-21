package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.TokenStoreContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.AclEntry
import java.nio.file.attribute.AclEntryPermission
import java.nio.file.attribute.AclEntryType
import java.nio.file.attribute.AclFileAttributeView
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.attribute.PosixFilePermissions
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS3 P9, DEC Q291: the owner-only token file in the instance folder. */
class TokenFileStoreTest : TokenStoreContract() {

    @TempDir
    lateinit var folder: Path

    private val file by lazy { folder.resolve("tokens.properties") }
    private val clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)
    private val log = RecordingLogger()

    override fun createStore(): TokenStore = TokenFileStore(file, clock, log)

    private val posix by lazy { "posix" in folder.fileSystem.supportedFileAttributeViews() }

    /** Linux and macOS: rw for the owner only; Windows: ACL entries for the running user only (CI only, not seen locally). */
    private fun assertOwnerOnly() {
        if (posix) {
            assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), Files.getPosixFilePermissions(file))
        } else {
            val owner = file.fileSystem.userPrincipalLookupService.lookupPrincipalByName(System.getProperty("user.name"))
            val acl = Files.getFileAttributeView(file, AclFileAttributeView::class.java).acl
            assertTrue(acl.isNotEmpty() && acl.all { it.principal() == owner && it.type() == AclEntryType.ALLOW }, "ACL $acl")
        }
    }

    /** Linux and macOS: readable by everyone; Windows: an extra entry that lets Everyone read. */
    private fun widen() {
        if (posix) {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--r--"))
        } else {
            val view = Files.getFileAttributeView(file, AclFileAttributeView::class.java)
            val everyone = file.fileSystem.userPrincipalLookupService.lookupPrincipalByGroupName("Everyone")
            view.acl = view.acl + AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(everyone)
                .setPermissions(AclEntryPermission.READ_DATA).build()
        }
    }

    @Test
    fun onlyTheOwnerMayReadOrWriteTheFileAndNoTemporaryFileIsLeft() {
        createStore().save(ChannelId(1), "one")

        assertOwnerOnly()
        assertEquals(listOf("tokens.properties"), Files.list(folder).use { files -> files.map { it.fileName.toString() }.toList() })
    }

    @Test
    fun aFileOthersCouldReadIsNarrowedToTheOwnerWithAWarning() {
        createStore().save(ChannelId(1), "one")
        widen()

        val store = createStore()

        assertOwnerOnly()
        assertEquals("one", store.load(ChannelId(1)))
        assertEquals(listOf("WARNING The token file $file could be read by other users; now only its owner can read it"), log.entries)
    }
}
