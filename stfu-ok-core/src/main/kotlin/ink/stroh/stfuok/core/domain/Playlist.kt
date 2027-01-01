package ink.stroh.stfuok.core.domain

import java.time.Instant

/** One of the channel's own YouTube playlists, as listed by YouTube (analysis/03 3.1, DEC Q50). */
data class Playlist(val id: String, val title: String, val publishedAt: Instant?)
