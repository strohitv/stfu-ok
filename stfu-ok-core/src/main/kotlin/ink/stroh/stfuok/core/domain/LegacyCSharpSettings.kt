package ink.stroh.stfuok.core.domain

/** Legacy C# Support (DEC X12, CS3 P4): the folder of the user's old stfu installation; blank while it is not set. */
data class LegacyCSharpSettings(val folder: String = "")
