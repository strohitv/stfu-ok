package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.VideoFiles
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.outbound.DirectoryListing
import ink.stroh.stfuok.core.port.outbound.FileSystemPort

/**
 * The one scan routine of the AutoUploader (spec/07): lists the video files
 * of a watched directory in queue order (analysis/05 1.3, 1.4).
 */
class DirectoryScanner(
    private val fs: FileSystemPort,
    private val rules: PathRules,
    private val settings: AutoUploaderSettings = AutoUploaderSettings(),
) {

    fun scan(path: WatchPath): List<FileEntry> {
        val top = fs.stat(path.directory) ?: return emptyList()
        return if (skipped(top, path)) emptyList() else scanDirectory(path.directory, path)
    }

    /**
     * Whether a file reported by the watcher passes the rules the scan applies to the files it lists,
     * including the hidden directories on its way from [path] (DEC Q30e).
     */
    fun accepts(file: FileEntry, path: WatchPath): Boolean =
        isWanted(file, path) && parents(file.path, path.directory).none { directory -> fs.stat(directory)?.let { skipped(it, path) } == true }

    /** The directories from the parent of [file] up to [top], both included. */
    private fun parents(file: String, top: String): List<String> =
        generateSequence(parentOf(file)) { parentOf(it) }.takeWhile { it.length >= top.length }.toList()

    private fun parentOf(path: String): String? = path.lastIndexOfAny(rules.separators.toCharArray()).takeIf { it > 0 }?.let { path.substring(0, it) }

    private fun isWanted(file: FileEntry, path: WatchPath) = !file.isDirectory && !file.hidden && wanted(file.name, path)

    /** A video the filter lists, not on the ignore list (DEC Q30a) and not starting with "_" (analysis/05 1.3, SC7). */
    private fun wanted(name: String, path: WatchPath) =
        !name.startsWith("_") && !rules.matchesFilter(name, settings.ignoredFiles) &&
            VideoFiles.isVideo(name) && rules.matchesFilter(name, path.filterPatterns)

    private fun skipped(directory: FileEntry, path: WatchPath) = directory.hidden && !path.includeHidden

    private fun scanDirectory(directory: String, path: WatchPath): List<FileEntry> {
        val entries = when (val listing = fs.list(directory)) {
            is DirectoryListing.Listed -> listing.entries
            is DirectoryListing.Unreadable -> {
                LOG.log(System.Logger.Level.WARNING, "Cannot scan {0}: {1}", directory, listing.reason)
                return emptyList()
            }
        }
        val files = entries.filter { isWanted(it, path) }.sortedWith(order(path.searchOrder))
        if (!path.recursive) return files
        val subdirectories = entries.filter { it.isDirectory && !skipped(it, path) }.sortedWith(BY_NAME)
        return files + subdirectories.flatMap { scanDirectory(it.path, path) }
    }

    companion object {
        /** JDK logging, no framework in the core (DEC Q29e). */
        private val LOG: System.Logger = System.getLogger(DirectoryScanner::class.java.name)

        /** The search order of the directory over all its files (DEC Q29b), ties in name order. */
        private fun order(searchOrder: SearchOrder): Comparator<FileEntry> = when (searchOrder) {
            SearchOrder.NAME_ASCENDING -> BY_NAME
            SearchOrder.NAME_DESCENDING -> BY_NAME.reversed()
            SearchOrder.CREATION_TIME_OLDEST_FIRST -> compareBy<FileEntry> { it.created }.then(BY_NAME)
            SearchOrder.CREATION_TIME_NEWEST_FIRST -> compareByDescending<FileEntry> { it.created }.then(BY_NAME)
            SearchOrder.LAST_WRITE_TIME_OLDEST_FIRST -> compareBy<FileEntry> { it.lastModified }.then(BY_NAME)
            SearchOrder.LAST_WRITE_TIME_NEWEST_FIRST -> compareByDescending<FileEntry> { it.lastModified }.then(BY_NAME)
            SearchOrder.SIZE_SMALLEST_FIRST -> compareBy<FileEntry> { it.size }.then(BY_NAME)
            SearchOrder.SIZE_LARGEST_FIRST -> compareByDescending<FileEntry> { it.size }.then(BY_NAME)
        }

        /** Name order ignoring case, ties in plain character order (DEC Q29d). */
        private val BY_NAME: Comparator<FileEntry> = compareBy<FileEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.name }
    }
}
