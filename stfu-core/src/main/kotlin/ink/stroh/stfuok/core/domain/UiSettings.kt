package ink.stroh.stfuok.core.domain

/** The settings of the user interface (DEC X3, Q242): [language] as a tag ("de", "en"), null until chosen. */
data class UiSettings(val language: String? = null)
