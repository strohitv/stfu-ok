package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import java.util.Base64

/** CS4 P7: one line per message, words separated by one space, every text as Base64 of its UTF-8 bytes. */
internal object HostLines {
    fun command(word: String, vararg texts: String): String = (listOf(word) + texts.map(::encode)).joinToString(" ")

    /** The answer in [line]; an unknown first word or a wrong number of texts is an error naming that word. */
    fun answer(line: String): HostAnswer {
        val words = line.split(' ')
        val word = words.first()
        val expected = TEXTS[word] ?: throw IllegalStateException("unknown host answer $word")
        if (words.size != expected + 1) throw IllegalStateException("broken host answer $word")
        return try {
            when (word) {
                "READY" -> HostAnswer.Ready
                "MET" -> HostAnswer.Met
                "WARNING" -> HostAnswer.Warning(decode(words[1]))
                "FAILED" -> HostAnswer.Failed(decode(words[1]))
                "VALUE" -> HostAnswer.Value(decode(words[1]))
                "COMPILE_ERROR" -> HostAnswer.CompileError(decode(words[1]))
                "RUNTIME_ERROR" -> HostAnswer.RuntimeError(decode(words[1]))
                else -> HostAnswer.Missing(LegacyCSharpRequirement.valueOf(words[1]), decode(words[2]))
            }
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("broken host answer $word", e)
        }
    }

    private fun encode(text: String) = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun decode(text: String) = String(Base64.getDecoder().decode(text), Charsets.UTF_8)

    /** The number of words after the first, per answer. */
    private val TEXTS = mapOf(
        "READY" to 0, "MET" to 0, "WARNING" to 1, "FAILED" to 1, "VALUE" to 1, "COMPILE_ERROR" to 1, "RUNTIME_ERROR" to 1, "MISSING" to 2,
    )
}

/** What the host answers (CS4 P7). */
internal sealed interface HostAnswer {
    data object Ready : HostAnswer

    data class Warning(val text: String) : HostAnswer

    data class Failed(val text: String) : HostAnswer

    data class Value(val text: String) : HostAnswer

    data class CompileError(val text: String) : HostAnswer

    data class RuntimeError(val text: String) : HostAnswer

    data object Met : HostAnswer

    data class Missing(val requirement: LegacyCSharpRequirement, val text: String) : HostAnswer
}
