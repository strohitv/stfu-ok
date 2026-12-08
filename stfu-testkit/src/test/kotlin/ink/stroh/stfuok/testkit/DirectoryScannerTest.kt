package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.DirectoryScanner
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import kotlin.test.Test
import kotlin.test.assertEquals

class DirectoryScannerTest {

    private val fs = InMemoryFileSystem()
    private val scanner = DirectoryScanner(fs, PathRules.LINUX)

    @Test
    fun aNonRecursiveScanFindsTheFilteredFilesOfTheDirectoryOnly() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.file("/videos/b.avi")
        fs.directory("/videos/sub")
        fs.file("/videos/sub/c.mp4")

        assertEquals(listOf("/videos/a.mp4"), scanner.scan(path("/videos")).map { it.path })
    }

    /** Depth-first, parent files before subdirectory files, subdirectories in name order (DEC Q29c). */
    @Test
    fun aRecursiveScanDescendsDepthFirstWithParentFilesFirst() {
        fs.directory("/videos")
        fs.directory("/videos/b")
        fs.file("/videos/b/b1.mp4")
        fs.directory("/videos/a")
        fs.directory("/videos/a/deep")
        fs.file("/videos/a/deep/d1.mp4")
        fs.file("/videos/a/a1.mp4")
        fs.file("/videos/top.mp4")

        assertEquals(
            listOf("/videos/top.mp4", "/videos/a/a1.mp4", "/videos/a/deep/d1.mp4", "/videos/b/b1.mp4"),
            scanner.scan(path("/videos", recursive = true)).map { it.path },
        )
    }

    private fun path(directory: String, recursive: Boolean = false, includeHidden: Boolean = false, filter: String = "*.mp4;*.mkv") =
        WatchPath.newWithDefaults(TestAccounts.A.id, directory, TemplateId(1))
            .copy(recursive = recursive, includeHidden = includeHidden, filterPatterns = filter)
}
