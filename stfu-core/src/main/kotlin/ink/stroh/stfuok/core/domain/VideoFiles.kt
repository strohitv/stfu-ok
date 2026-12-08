package ink.stroh.stfuok.core.domain

/** The video file types of the old app (IsVideoAnalyzer, analysis/05 1.3); checked on top of the directory filter. */
object VideoFiles {
    private val EXTENSIONS = listOf(
        ".mkv", ".mov", ".mp4", ".avi", ".wmv", ".mpegps", ".flv", ".3gp",
        ".webm", ".ogv", ".mpg", ".mpeg", ".m2v", ".3g2", ".ogg",
    )

    /** Case is ignored on every OS (DEC Q29g). */
    fun isVideo(fileName: String): Boolean = EXTENSIONS.any { fileName.endsWith(it, ignoreCase = true) }
}
