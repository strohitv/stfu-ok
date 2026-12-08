package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.outbound.DirectoryListing
import ink.stroh.stfuok.core.port.outbound.FileSystemPort

/**
 * The one scan routine of the AutoUploader (spec/07): lists the video files
 * of a watched directory in queue order (analysis/05 1.3, 1.4).
 */
class DirectoryScanner(private val fs: FileSystemPort, private val rules: PathRules) {

    fun scan(path: WatchPath): List<FileEntry> {
        val listing = fs.list(path.directory) as DirectoryListing.Listed
        return listing.entries.filter { !it.isDirectory && rules.matchesFilter(it.name, path.filterPatterns) }
    }
}
