package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.DirectoryListing
import ink.stroh.stfuok.core.port.outbound.FileOperation
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Contract every [FileSystemPort] implementation must fulfil. A real
 * adapter builds the given tree on disk in a temporary directory; paths are
 * given relative to [root].
 */
abstract class FileSystemPortContract {

    /** Builds the tree and returns the port plus the root that the relative paths start from. */
    protected abstract fun createFileSystem(tree: Tree): Pair<FileSystemPort, String>

    /** Directories, files (with size) and hidden directories relative to the root, "/"-separated. */
    data class Tree(
        val directories: List<String> = emptyList(),
        val files: Map<String, Long> = emptyMap(),
        val hiddenDirectories: List<String> = emptyList(),
        val unreadableDirectories: List<String> = emptyList(),
        val lockedFiles: List<String> = emptyList(),
    )

    @Test
    fun anExistingFileIsReportedWithNameAndSizeAndAMissingOneIsNot() {
        val (fs, root) = createFileSystem(Tree(directories = listOf("videos"), files = mapOf("videos/clip.mp4" to 42)))

        val entry = fs.stat("$root/videos/clip.mp4")

        assertEquals(listOf<Any?>("clip.mp4", false, 42L), listOf(entry?.name, entry?.isDirectory, entry?.size))
        assertNull(fs.stat("$root/videos/other.mp4"))
    }

    @Test
    fun aListingHoldsTheDirectChildrenWithTheirKindAndHiddenFlag() {
        val (fs, root) = createFileSystem(
            Tree(
                directories = listOf("videos", "videos/sub"),
                hiddenDirectories = listOf("videos/.secret"),
                files = mapOf("videos/a.mp4" to 1, "videos/sub/b.mp4" to 2),
            ),
        )

        val listing = fs.list("$root/videos") as DirectoryListing.Listed

        assertEquals(
            setOf("a.mp4 file visible", "sub directory visible", ".secret directory hidden"),
            listing.entries.map { "${it.name} ${if (it.isDirectory) "directory" else "file"} ${if (it.hidden) "hidden" else "visible"}" }.toSet(),
        )
    }

    @Test
    fun aDirectoryThatCannotBeReadIsReportedAsUnreadable() {
        val (fs, root) = createFileSystem(Tree(unreadableDirectories = listOf("locked")))

        assertTrue(fs.list("$root/locked") is DirectoryListing.Unreadable)
    }

    @Test
    fun aFileAnotherProgramHoldsCannotBeOpenedForWriting() {
        val (fs, root) = createFileSystem(
            Tree(directories = listOf("videos"), files = mapOf("videos/done.mp4" to 1, "videos/busy.mp4" to 1), lockedFiles = listOf("videos/busy.mp4")),
        )

        assertEquals(listOf(true, false), listOf(fs.canOpenForWriting("$root/videos/done.mp4"), fs.canOpenForWriting("$root/videos/busy.mp4")))
    }

    /** DEC Q46: the file is at the target with its size and gone from the source. */
    @Test
    fun aMovedFileIsAtTheTargetAndNoLongerAtTheSource() {
        val (fs, root) = createFileSystem(Tree(directories = listOf("videos", "done"), files = mapOf("videos/clip.mp4" to 42)))

        val change = fs.move("$root/videos/clip.mp4", "$root/done/clip.mp4")

        assertEquals(FileOperation.Done, change)
        assertEquals(42L, fs.stat("$root/done/clip.mp4")?.size)
        assertNull(fs.stat("$root/videos/clip.mp4"))
    }

    /** DEC Q46: an existing target is never overwritten; both files stay as they are. */
    @Test
    fun aMoveOntoAnExistingFileFailsAndChangesNothing() {
        val (fs, root) = createFileSystem(Tree(directories = listOf("videos", "done"), files = mapOf("videos/clip.mp4" to 42, "done/clip.mp4" to 7)))

        val change = fs.move("$root/videos/clip.mp4", "$root/done/clip.mp4")

        assertTrue(change is FileOperation.Failed)
        assertEquals(listOf(42L, 7L), listOf(fs.stat("$root/videos/clip.mp4")?.size, fs.stat("$root/done/clip.mp4")?.size))
    }

    /** DEC Q46: a missing target directory is created with its parents; an existing one is fine. */
    @Test
    fun aDirectoryIsCreatedWithItsMissingParents() {
        val (fs, root) = createFileSystem(Tree(directories = listOf("done")))

        val changes = listOf(fs.createDirectory("$root/archive/2026"), fs.createDirectory("$root/done"))

        assertEquals(listOf<FileOperation>(FileOperation.Done, FileOperation.Done), changes)
        assertEquals(listOf(true, true), listOf(fs.stat("$root/archive")?.isDirectory, fs.stat("$root/archive/2026")?.isDirectory))
    }

    /** A move needs the target directory; the source stays where it was. */
    @Test
    fun aMoveIntoAMissingDirectoryFails() {
        val (fs, root) = createFileSystem(Tree(directories = listOf("videos"), files = mapOf("videos/clip.mp4" to 42)))

        val change = fs.move("$root/videos/clip.mp4", "$root/done/clip.mp4")

        assertTrue(change is FileOperation.Failed)
        assertEquals(42L, fs.stat("$root/videos/clip.mp4")?.size)
    }
}
