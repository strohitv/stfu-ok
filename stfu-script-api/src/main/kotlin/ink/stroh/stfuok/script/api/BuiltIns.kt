@file:Suppress("FunctionName")

package ink.stroh.stfuok.script.api

import java.nio.file.Files
import java.nio.file.Path

/** Removes the leading "0" characters, but keeps a last one (analysis/06 1.7). */
fun RemoveLeadingZeros(input: String): String = input.trimStart('0').ifEmpty { input.take(1) }

/** The [numberToFind]-th number in [input], counted from 1; "" if there are fewer (analysis/06 1.7, DEC Q86). */
fun FindNumber(input: String, numberToFind: Int = 1): String =
    Regex("[0-9]+([.,][0-9]+)?").findAll(input).elementAtOrNull(numberToFind - 1)?.value ?: ""

/**
 * The whole file [path] as UTF-8 text without a byte order mark (DEC Q85); "" if it is no existing file, also for a
 * directory (StandardFunctions.cs:31, File.Exists). A file that cannot be read is an error of the script.
 */
fun ReadFile(path: String): String {
    val file = Path.of(path)
    return if (Files.isRegularFile(file)) Files.readString(file).removePrefix("\uFEFF") else ""
}

/** Kotlin spelling of [ReadFile] (DEC Q85). */
fun readFile(path: String): String = ReadFile(path)

/** Kotlin spelling of [FindNumber] (DEC Q85). */
fun findNumber(input: String, numberToFind: Int = 1): String = FindNumber(input, numberToFind)

/** Kotlin spelling of [RemoveLeadingZeros] (DEC Q85). */
fun removeLeadingZeros(input: String): String = RemoveLeadingZeros(input)
