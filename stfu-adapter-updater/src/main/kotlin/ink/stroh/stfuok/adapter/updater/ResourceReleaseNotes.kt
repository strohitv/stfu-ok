package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes

/**
 * The release notes of the installed version (DEC Q19, J5): the UTF-8 resource
 * [folder]release-notes-<[language]>.md (Markdown, DEC Q397), else the German ones (DEC Q243, Q245); null when the build has none.
 */
class ResourceReleaseNotes(private val current: () -> String, private val folder: String = "release-notes/") : InstalledReleaseNotes {
    constructor(language: String, folder: String = "release-notes/") : this({ language }, folder)

    /** The app's language at this moment (DEC X5). */
    val language: String get() = current()

    override fun releaseNotes(): ReleaseNotes? = language.let { read(it) ?: read("de") }?.let { ReleaseNotes(it, null) }

    private fun read(language: String): String? =
        ResourceReleaseNotes::class.java.classLoader.getResourceAsStream("${folder}release-notes-$language.md")?.use { String(it.readAllBytes(), Charsets.UTF_8) }
}
