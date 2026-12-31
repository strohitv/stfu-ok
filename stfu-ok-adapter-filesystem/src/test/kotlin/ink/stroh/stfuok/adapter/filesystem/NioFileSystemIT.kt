package ink.stroh.stfuok.adapter.filesystem

import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.testkit.FileSystemPortContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.AclEntry
import java.nio.file.attribute.AclEntryPermission
import java.nio.file.attribute.AclEntryType
import java.nio.file.attribute.AclFileAttributeView
import java.nio.file.attribute.DosFileAttributeView
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions

/** The java.nio adapter on real temporary directories (spec/07 Tests, DEC Q113); runs on every OS in the CI matrix. */
class NioFileSystemIT : FileSystemPortContract() {

    @TempDir
    lateinit var root: Path

    /** Locks held for [Tree.lockedFiles], like another program that still writes. */
    private val locks = mutableListOf<FileChannel>()

    /** Gives [Tree.unreadableDirectories] their permissions back, so JUnit can delete the temporary directory. */
    private val restores = mutableListOf<() -> Unit>()

    override fun createFileSystem(tree: Tree): Pair<FileSystemPort, String> {
        (tree.directories + tree.hiddenDirectories + tree.unreadableDirectories).forEach { Files.createDirectories(root.resolve(it)) }
        tree.files.forEach { (file, size) -> Files.write(root.resolve(file), ByteArray(size.toInt())) }
        tree.hiddenDirectories.forEach { hide(root.resolve(it)) }
        tree.unreadableDirectories.forEach { forbidReading(root.resolve(it)) }
        tree.lockedFiles.forEach { file ->
            val channel = FileChannel.open(root.resolve(file), StandardOpenOption.WRITE)
            locks += channel
            channel.lock()
        }
        return NioFileSystem() to root.toString()
    }

    /** Windows: JUnit's cleanup walks the tree, and a directory that denies listing cannot be deleted. */
    @AfterEach
    fun release() {
        locks.forEach { it.close() }
        restores.forEach { it() }
    }

    /** A leading dot hides on Linux and macOS; Windows needs the DOS attribute as well. */
    private fun hide(path: Path) {
        Files.getFileAttributeView(path, DosFileAttributeView::class.java)?.setHidden(true)
    }

    private fun forbidReading(path: Path) {
        val posix = Files.getFileAttributeView(path, PosixFileAttributeView::class.java)
        if (posix != null) {
            val original = posix.readAttributes().permissions()
            restores += { posix.setPermissions(original) }
            return posix.setPermissions(PosixFilePermissions.fromString("---------"))
        }
        val acl = Files.getFileAttributeView(path, AclFileAttributeView::class.java)
        val original = acl.acl
        restores += { acl.acl = original }
        val deny = AclEntry.newBuilder().setType(AclEntryType.DENY).setPrincipal(acl.owner)
            .setPermissions(AclEntryPermission.LIST_DIRECTORY, AclEntryPermission.READ_DATA).build()
        acl.acl = listOf(deny) + acl.acl
    }
}
