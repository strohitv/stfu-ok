package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.DirectoryScanner
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import java.time.Instant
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

    /** One order over all files of a directory (DEC Q29b); ties in name order. */
    @Test
    fun filesComeInTheSearchOrderOfTheDirectory() {
        val t1 = Instant.parse("2026-01-01T00:00:00Z")
        val t2 = t1.plusSeconds(60)
        val t3 = t2.plusSeconds(60)
        fs.directory("/videos")
        fs.file("/videos/b.mp4", size = 300, created = t2, lastModified = t1)
        fs.file("/videos/d.mp4", size = 100, created = t3, lastModified = t1)
        fs.file("/videos/a.mp4", size = 100, created = t3, lastModified = t3)
        fs.file("/videos/C.mp4", size = 200, created = t1, lastModified = t2)
        val expected = mapOf(
            SearchOrder.NAME_ASCENDING to "a b C d",
            SearchOrder.NAME_DESCENDING to "d C b a",
            SearchOrder.CREATION_TIME_OLDEST_FIRST to "C b a d",
            SearchOrder.CREATION_TIME_NEWEST_FIRST to "a d b C",
            SearchOrder.LAST_WRITE_TIME_OLDEST_FIRST to "b d C a",
            SearchOrder.LAST_WRITE_TIME_NEWEST_FIRST to "a C b d",
            SearchOrder.SIZE_SMALLEST_FIRST to "a d C b",
            SearchOrder.SIZE_LARGEST_FIRST to "b C a d",
        )

        for ((order, names) in expected) {
            val found = scanner.scan(path("/videos").copy(searchOrder = order))

            assertEquals(names, found.joinToString(" ") { it.name.removeSuffix(".mp4") }, "$order")
        }
    }

    @Test
    fun anUnreadableDirectoryIsSkippedAndTheRestIsScanned() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.unreadable("/videos/locked")
        fs.directory("/videos/open")
        fs.file("/videos/open/b.mp4")
        fs.unreadable("/elsewhere")

        assertEquals(listOf("/videos/a.mp4", "/videos/open/b.mp4"), scanner.scan(path("/videos", recursive = true)).map { it.path })
        assertEquals(emptyList(), scanner.scan(path("/elsewhere")))
    }

    /** spec/07: temporary and partial files are ignored; the list is a setting (DEC Q30a). */
    @Test
    fun filesOnTheIgnoreListAreSkipped() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.file("/videos/b.partial.mp4")
        val custom = DirectoryScanner(fs, PathRules.LINUX, AutoUploaderSettings(ignoredFiles = "*.partial.mp4"))

        assertEquals(listOf("/videos/a.mp4"), custom.scan(path("/videos")).map { it.path })
    }

    /** DEC Q30e: hidden files are always skipped; the old app did not filter them. */
    @Test
    fun hiddenFilesAreSkipped() {
        fs.directory("/videos")
        fs.file("/videos/a.mp4")
        fs.file("/videos/.b.mp4", hidden = true)

        assertEquals(listOf("/videos/a.mp4"), scanner.scan(path("/videos", includeHidden = true)).map { it.path })
    }

    private fun path(directory: String, recursive: Boolean = false, includeHidden: Boolean = false, filter: String = "*.mp4;*.mkv") =
        WatchPath.newWithDefaults(TestAccounts.A.id, directory, TemplateId(1))
            .copy(recursive = recursive, includeHidden = includeHidden, filterPatterns = filter)
}
