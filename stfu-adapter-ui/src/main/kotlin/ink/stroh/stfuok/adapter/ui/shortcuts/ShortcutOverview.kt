package ink.stroh.stfuok.adapter.ui.shortcuts

/**
 * The list of the overview "Tastenkürzel" (KB3 part E, DEC Q344 a), read from /ui/shortcuts.txt: a section per window
 * ("[<title key>] [@ps] <views>"), then "<keys> = <text key>" lines, "code:" before a key made in code.
 */
object ShortcutOverview {
    data class Entry(val keys: List<String>, val textKey: String, val code: Boolean)

    /** [playlistService]: its texts come from the playlist service window's bundle. */
    data class Window(val titleKey: String, val playlistService: Boolean, val views: List<String>, val entries: List<Entry>)

    fun load(): List<Window> {
        val lines = ShortcutOverview::class.java.getResourceAsStream("/ui/shortcuts.txt")!!.bufferedReader(Charsets.UTF_8).readLines()
            .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val windows = mutableListOf<Window>()
        lines.forEach { line ->
            if (line.startsWith("[")) {
                val title = line.substringAfter("[").substringBefore("]")
                val rest = line.substringAfter("]").trim()
                val ps = rest.startsWith("@ps")
                val views = rest.removePrefix("@ps").split(',').map { it.trim() }.filter { it.isNotEmpty() }
                windows += Window(title, ps, views, emptyList())
            } else {
                val code = line.startsWith("code:")
                val (keys, text) = line.removePrefix("code:").split(" = ", limit = 2).map { it.trim() }
                val window = windows.removeLast()
                windows += window.copy(entries = window.entries + Entry(keys.split(',').map { it.trim() }, text, code))
            }
        }
        return windows
    }
}
