package ink.stroh.stfuok.playlistservice.adapter.credentials

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.AclEntry
import java.nio.file.attribute.AclEntryPermission
import java.nio.file.attribute.AclEntryType
import java.nio.file.attribute.AclFileAttributeView
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.attribute.PosixFilePermissions

/**
 * PS3 P9: files only their owner may read and write: POSIX 600 (Linux, macOS); on Windows an ACL with one entry,
 * for the running user (an elevated process's files may belong to the Administrators group), and no inherited
 * entries. Other file systems keep what they allow. Public for the service app (access key, TLS key; PS5 R1).
 */
object OwnerOnlyFiles {
    private val OWNER_READ_WRITE = setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)

    /** A new empty temporary file in [folder] that is owner-only from the start (POSIX) or before anything is written. */
    fun createTemporary(folder: Path, prefix: String): Path =
        if (posix(folder)) {
            Files.createTempFile(folder, prefix, ".tmp", PosixFilePermissions.asFileAttribute(OWNER_READ_WRITE))
        } else {
            Files.createTempFile(folder, prefix, ".tmp").also(::restrict)
        }

    /** Makes [file] owner-only; true when others could reach it before. */
    fun restrict(file: Path): Boolean {
        if (posix(file)) {
            if (Files.getPosixFilePermissions(file) == OWNER_READ_WRITE) return false
            Files.setPosixFilePermissions(file, OWNER_READ_WRITE)
            return true
        }
        val view = Files.getFileAttributeView(file, AclFileAttributeView::class.java) ?: return false
        val owner = file.fileSystem.userPrincipalLookupService.lookupPrincipalByName(System.getProperty("user.name"))
        val ownerOnly = listOf(
            AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(owner).setPermissions(AclEntryPermission.entries.toSet()).build(),
        )
        val current = view.acl
        if (current.isNotEmpty() && current.all { it.principal() == owner && it.type() == AclEntryType.ALLOW }) return false
        view.acl = ownerOnly
        return true
    }

    private fun posix(path: Path) = "posix" in path.fileSystem.supportedFileAttributeViews()
}
