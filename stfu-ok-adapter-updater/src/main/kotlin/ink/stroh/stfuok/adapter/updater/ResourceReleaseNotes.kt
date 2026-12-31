package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes

/**
 * The release notes of the installed version (DEC Q19, J5): the UTF-8 resource
 * [folder]release-notes-<[language]>.md (Markdown, DEC Q397), else the German ones (DEC Q243, Q245); null when the
 * build has none. Their page is the read file on GitHub ([pages]), if given.
 */
class ResourceReleaseNotes(
    private val current: () -> String,
    private val folder: String = "release-notes/",
    private val pages: InstalledNotesPages? = null,
) : InstalledReleaseNotes {
    constructor(language: String, folder: String = "release-notes/", pages: InstalledNotesPages? = null) : this({ language }, folder, pages)

    /** The app's language at this moment (DEC X5). */
    val language: String get() = current()

    override fun releaseNotes(): ReleaseNotes? = language.let { read(it) ?: read("de") }

    private fun read(language: String): ReleaseNotes? {
        val file = "release-notes-$language.md"
        val text = ResourceReleaseNotes::class.java.classLoader.getResourceAsStream(folder + file)?.use { String(it.readAllBytes(), Charsets.UTF_8) }
        return text?.let { ReleaseNotes(it, pages?.of(file)) }
    }
}

/** Where GitHub shows the installed notes (DEC Q397, AC7 P3): [folder] is where their files lie in [repository]. */
data class InstalledNotesPages(val repository: String, val version: String, val folder: String = FOLDER) {
    /** The version's tag; a build that is no release has none and links to main. */
    private val ref: String get() = if (version.endsWith("-SNAPSHOT")) "main" else "v$version"

    fun of(file: String): String = page(repository, ref, folder + file)

    companion object {
        /** Where the app's notes lie in the repository (AC7 P1). */
        const val FOLDER = "stfu-ok-app/src/main/resources/release-notes/"

        /** How GitHub shows the file at [path] of [repository] at [ref] (a tag or a branch). */
        fun page(repository: String, ref: String, path: String): String = "https://github.com/$repository/blob/$ref/$path"
    }
}
