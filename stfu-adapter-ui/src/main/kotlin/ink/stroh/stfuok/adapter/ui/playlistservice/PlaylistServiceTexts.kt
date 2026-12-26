package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.playlistservice.window.WindowTexts
import java.util.Locale

/** A text of the playlist service window's bundle, for the overview "Tastenkürzel" (KB3 part E). */
object PlaylistServiceTexts {
    fun text(locale: Locale, key: String): String = WindowTexts(locale).text(key)
}
