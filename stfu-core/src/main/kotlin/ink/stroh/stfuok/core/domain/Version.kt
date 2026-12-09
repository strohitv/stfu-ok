package ink.stroh.stfuok.core.domain

/** A Semantic Versioning 2.0 version of the app (DEC Q61); build metadata is dropped, it never affects the order. */
data class Version(val major: Long, val minor: Long, val patch: Long, val preRelease: List<String> = emptyList()) {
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
