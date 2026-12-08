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

    /** analysis/05 1.4: hidden directories, the configured one included, only with "search hidden". */
    @Test
    fun hiddenDirectoriesAreSearchedOnlyWithSearchHidden() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.directory("/videos/.hidden", hidden = true)
        fs.file("/videos/.hidden/h.mp4")
        fs.directory("/secret", hidden = true)
        fs.file("/secret/s.mp4")

        assertEquals(listOf("/videos/a.mp4"), scanner.scan(path("/videos", recursive = true)).map { it.path })
        assertEquals(emptyList(), scanner.scan(path("/secret", recursive = true)).map { it.path })
        assertEquals(
            listOf("/videos/a.mp4", "/videos/.hidden/h.mp4"),
            scanner.scan(path("/videos", recursive = true, includeHidden = true)).map { it.path },
        )
        assertEquals(listOf("/secret/s.mp4"), scanner.scan(path("/secret", recursive = true, includeHidden = true)).map { it.path })
    }

    /** The old extension list (IsVideoAnalyzer) applies on top of the filter, ignoring case (DEC Q29g). */
    @Test
    fun onlyVideoFilesAreFoundEvenWithAWideFilter() {
        fs.directory("/videos")
        listOf("a.mkv", "b.MOV", "c.mp4", "d.avi", "e.wmv", "f.mpegps", "g.flv", "h.3gp", "i.webm", "j.ogv", "k.mpg", "l.mpeg", "m.m2v", "n.3g2", "o.ogg")
            .forEach { fs.file("/videos/$it") }
        fs.file("/videos/notes.txt")
        fs.file("/videos/clip.mp4.part")

        assertEquals(15, scanner.scan(path("/videos", filter = "*")).size)
        assertEquals(emptyList(), scanner.scan(path("/videos", filter = "*")).filter { it.name == "notes.txt" || it.name.endsWith(".part") })
    }

    /** Underscore rule on the file name, also in subdirectories (SC7 fixes the old gap); "_" directories are not ignored. */
    @Test
    fun filesStartingWithAnUnderscoreAreIgnored() {
        fs.directory("/videos")
        fs.file("/videos/_draft.mp4")
        fs.file("/videos/final.mp4")
        fs.directory("/videos/_raw")
        fs.file("/videos/_raw/_cut.mp4")
        fs.file("/videos/_raw/take.mp4")

        assertEquals(listOf("/videos/final.mp4", "/videos/_raw/take.mp4"), scanner.scan(path("/videos", recursive = true)).map { it.path })
    }

    private fun path(directory: String, recursive: Boolean = false, includeHidden: Boolean = false, filter: String = "*.mp4;*.mkv") =
        WatchPath.newWithDefaults(TestAccounts.A.id, directory, TemplateId(1))
            .copy(recursive = recursive, includeHidden = includeHidden, filterPatterns = filter)
}
