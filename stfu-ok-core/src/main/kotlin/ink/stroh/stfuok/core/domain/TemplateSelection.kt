package ink.stroh.stfuok.core.domain

/**
 * The closest-directory rule of the old app (analysis/05 2.1, DEC QL13),
 * with a file outside the directory never matching (SC6). Pure: the caller
 * passes the candidate directories; nothing here touches the file system.
 */
class TemplateSelection(private val rules: PathRules) {

    /** The matching directory with the smallest distance; on a tie the one listed first (analysis/05 2.1). */
    fun closest(file: String, candidates: List<WatchPath>): WatchPath? =
        candidates.mapNotNull { path -> distance(file, path)?.let { path to it } }.minByOrNull { it.second }?.first

    /** Steps from the file's directory up to [path]'s directory, or null if [path] does not match. */
    fun distance(file: String, path: WatchPath): Int? {
        val fileSegments = segments(file)
        if (!rules.matchesFilter(fileSegments.last(), path.filterPatterns)) return null
        val fileDirectory = fileSegments.dropLast(1)
        val directory = segments(path.directory)
        if (fileDirectory.size < directory.size) return null
        if (directory.indices.any { !rules.sameName(fileDirectory[it], directory[it]) }) return null
        val steps = fileDirectory.size - directory.size
        return if (steps == 0 || path.recursive) steps else null
    }

    private fun segments(path: String): List<String> =
        path.split(*rules.separators.toCharArray()).filter { it.isNotEmpty() }
}
