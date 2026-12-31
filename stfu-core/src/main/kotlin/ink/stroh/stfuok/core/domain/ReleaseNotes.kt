package ink.stroh.stfuok.core.domain

/** Release notes (DEC Q397): [text] as written (Markdown), and [page], where a browser shows them, if known. */
data class ReleaseNotes(val text: String, val page: String?)
