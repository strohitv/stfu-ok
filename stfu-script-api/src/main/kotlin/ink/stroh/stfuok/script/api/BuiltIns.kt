@file:Suppress("FunctionName")

package ink.stroh.stfuok.script.api

/** Removes the leading "0" characters, but keeps a last one (analysis/06 1.7). */
fun RemoveLeadingZeros(input: String): String = input.trimStart('0').ifEmpty { input.take(1) }
