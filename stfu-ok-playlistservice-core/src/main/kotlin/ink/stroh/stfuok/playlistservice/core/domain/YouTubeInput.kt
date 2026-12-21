package ink.stroh.stfuok.playlistservice.core.domain

import java.net.URI
import java.net.URISyntaxException

/** Reads a video or playlist the user typed: an id or a YouTube link (PS2 P8). */
object YouTubeInput {

    private val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    private val PLAYLIST_ID = Regex("[A-Za-z0-9_-]{12,64}")
    private val YOUTUBE_HOSTS = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")
    private const val SHORT_HOST = "youtu.be"

    /** The video id of [input], or null when it is neither a video id nor a video link. */
    fun videoId(input: String): String? {
        val text = input.trim()
        if (VIDEO_ID.matches(text)) return text
        val uri = parse(text) ?: return null
        val host = uri.host?.lowercase() ?: return null
        val candidate = when {
            host == SHORT_HOST -> uri.path.removePrefix("/")
            host !in YOUTUBE_HOSTS -> null
            uri.path.startsWith("/shorts/") -> uri.path.removePrefix("/shorts/")
            uri.path == "/watch" -> queryValue(uri, "v")
            else -> null
        }
        return candidate?.takeIf { VIDEO_ID.matches(it) }
    }

    /** The playlist id of [input], or null when it is neither a playlist id nor a link with "list=". */
    fun playlistId(input: String): String? {
        val text = input.trim()
        if (PLAYLIST_ID.matches(text)) return text
        val uri = parse(text) ?: return null
        if (uri.host?.lowercase() !in YOUTUBE_HOSTS) return null
        return queryValue(uri, "list")?.takeIf { PLAYLIST_ID.matches(it) }
    }

    private fun parse(text: String): URI? = try {
        URI(text).takeIf { it.scheme == "http" || it.scheme == "https" }
    } catch (_: URISyntaxException) {
        null
    }

    private fun queryValue(uri: URI, name: String): String? =
        uri.rawQuery?.split('&')?.map { it.split('=', limit = 2) }
            ?.firstOrNull { it.size == 2 && it[0] == name }?.get(1)
}
