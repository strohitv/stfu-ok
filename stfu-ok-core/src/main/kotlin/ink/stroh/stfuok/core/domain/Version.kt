package ink.stroh.stfuok.core.domain

/** A Semantic Versioning 2.0 version of the app (DEC Q61); build metadata is dropped, it never affects the order. */
data class Version(val major: Long, val minor: Long, val patch: Long, val preRelease: List<String> = emptyList()) : Comparable<Version> {
    val isPreRelease: Boolean get() = preRelease.isNotEmpty()

    /** "1.2.3" or "1.2.3-beta.1". */
    override fun toString(): String = "$major.$minor.$patch" + if (isPreRelease) preRelease.joinToString(".", prefix = "-") else ""

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor, Version::patch).takeIf { it != 0 }
            ?: comparePreRelease(other)

    /** A release is above its pre-releases; identifiers compare numerically or in ASCII order, numbers first. */
    private fun comparePreRelease(other: Version): Int {
        if (preRelease.isEmpty() || other.preRelease.isEmpty()) return other.preRelease.size.coerceAtMost(1) - preRelease.size.coerceAtMost(1)
        for ((mine, theirs) in preRelease.zip(other.preRelease)) {
            val a = mine.toLongOrNull()
            val b = theirs.toLongOrNull()
            val result = when {
                a != null && b != null -> a.compareTo(b)
                a != null -> -1
                b != null -> 1
                else -> mine.compareTo(theirs)
            }
            if (result != 0) return result
        }
        return preRelease.size.compareTo(other.preRelease.size)
    }

    companion object {
        /** "1.2.3", "v1.2.3-beta.1+build.5"; null for anything else. */
        fun parse(text: String): Version? {
            val match = PATTERN.matchEntire(text) ?: return null
            val (major, minor, patch, preRelease) = match.destructured
            return Version(
                major.toLongOrNull() ?: return null,
                minor.toLongOrNull() ?: return null,
                patch.toLongOrNull() ?: return null,
                if (preRelease.isEmpty()) emptyList() else preRelease.split('.'),
            )
        }

        private const val NUMBER = "0|[1-9]\\d*"
        private const val IDENTIFIER = "0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*"
        private val PATTERN = Regex(
            "v?($NUMBER)\\.($NUMBER)\\.($NUMBER)(?:-((?:$IDENTIFIER)(?:\\.(?:$IDENTIFIER))*))?(?:\\+[0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*)?",
        )
    }
}
