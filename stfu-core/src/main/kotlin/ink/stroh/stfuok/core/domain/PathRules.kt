package ink.stroh.stfuok.core.domain

/**
 * How paths of the running OS compare (DEC Q26): whether case matters and
 * which characters separate directories. The adapter injects the rule.
 */
data class PathRules(val caseSensitive: Boolean, val separators: Set<Char>) {

    /** Whether two names of files or directories are the same under this rule. */
    fun sameName(a: String, b: String): Boolean = a.equals(b, ignoreCase = !caseSensitive)

    /** Whether [fileName] matches one of the ";"-separated [patterns] (DEC Q27, Q28e). */
    fun matchesFilter(fileName: String, patterns: String): Boolean =
        patterns.split(';').map { it.trim() }.filter { it.isNotEmpty() }.any { globToRegex(it).matches(fileName) }

    /** Only "*" (any run of characters) and "?" (one character) are wildcards. */
    private fun globToRegex(pattern: String): Regex =
        Regex(
            pattern.split('*').joinToString(".*") { part -> part.split('?').joinToString(".") { Regex.escape(it) } },
            if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE),
        )

    companion object {
        val WINDOWS = PathRules(caseSensitive = false, separators = setOf('\\', '/'))
        val MACOS = PathRules(caseSensitive = false, separators = setOf('/'))
        val LINUX = PathRules(caseSensitive = true, separators = setOf('/'))
    }
}
