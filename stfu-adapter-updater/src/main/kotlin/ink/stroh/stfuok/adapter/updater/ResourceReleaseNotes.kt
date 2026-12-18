package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.InstalledReleaseNotes

/**
 * The release notes of the installed version (DEC Q19, J5): the UTF-8 resource
 * [folder]release-notes-<[language]>.html, else the German ones (DEC Q243, Q245); null when the build has none.
 */
class ResourceReleaseNotes(private val language: String, private val folder: String = "release-notes/") : InstalledReleaseNotes {
    override fun releaseNotes(): String? = read(language) ?: read("de")

    private fun read(language: String): String? =
        ResourceReleaseNotes::class.java.classLoader.getResourceAsStream("${folder}release-notes-$language.html")?.use { String(it.readAllBytes(), Charsets.UTF_8) }
}
