@file:Suppress("FunctionName")

package ink.stroh.stfuok.script.api

/** Removes the leading "0" characters, but keeps a last one (analysis/06 1.7). */
fun RemoveLeadingZeros(input: String): String = input.trimStart('0').ifEmpty { input.take(1) }

/** The [numberToFind]-th number in [input], counted from 1; "" if there are fewer (analysis/06 1.7, DEC Q86). */
fun FindNumber(input: String, numberToFind: Int = 1): String =
    Regex("[0-9]+([.,][0-9]+)?").findAll(input).elementAtOrNull(numberToFind - 1)?.value ?: ""
