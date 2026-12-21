package ink.stroh.stfuok.playlistservice.core.domain

import java.time.Instant

enum class Privacy { PUBLIC, UNLISTED, PRIVATE }

/** What YouTube says about a video: its title, privacy and planned publication time (if any). */
data class VideoInfo(val title: String, val privacy: Privacy, val publishAt: Instant?)
