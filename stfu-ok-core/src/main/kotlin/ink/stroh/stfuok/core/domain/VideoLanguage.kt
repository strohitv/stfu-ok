package ink.stroh.stfuok.core.domain

/** A language YouTube offers for a video: its id, its language code [hl] and its name in the app's UI language (analysis/03 Y14, DEC Q106). */
data class VideoLanguage(val id: String, val hl: String, val name: String)
