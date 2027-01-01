package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import org.junit.jupiter.api.Test
import java.util.Base64
import kotlin.test.assertEquals

/** CS4 P7: the lines between the client and the host; every text is Base64 of its UTF-8 bytes. */
class HostLinesTest {

    private fun b64(text: String) = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    @Test
    fun aCommandIsItsWordAndItsTextsInBase64() {
        val text = "Let's Play \"Zelda\"\r\nÄöü ß"

        assertEquals("CONSTANT ${b64("template")} ${b64(text)}", HostLines.command("CONSTANT", "template", text))
        assertEquals("RUN ${b64("")}", HostLines.command("RUN", ""))
        assertEquals("START", HostLines.command("START"))
    }

    @Test
    fun everyAnswerIsDecoded() {
        val text = "zwei\nZeilen \"äö\""

        assertEquals(
            listOf(
                HostAnswer.Ready, HostAnswer.Warning(text), HostAnswer.Failed(text), HostAnswer.Value(text), HostAnswer.Value(""),
                HostAnswer.CompileError(text), HostAnswer.RuntimeError(text), HostAnswer.Met,
                HostAnswer.Missing(LegacyCSharpRequirement.ROSLYN, text),
            ),
            listOf(
                "READY", "WARNING ${b64(text)}", "FAILED ${b64(text)}", "VALUE ${b64(text)}", "VALUE ", "COMPILE_ERROR ${b64(text)}",
                "RUNTIME_ERROR ${b64(text)}", "MET", "MISSING ROSLYN ${b64(text)}",
            ).map(HostLines::answer),
        )
    }

    @Test
    fun anUnknownOrBrokenAnswerIsAnErrorNamingItsFirstWord() {
        val errors = listOf("HELLO", "VALUE !!!", "VALUE", "MISSING NOTHING ${b64("x")}", "READY ${b64("x")}", "")
            .map { line -> runCatching { HostLines.answer(line) }.exceptionOrNull()?.message }

        assertEquals(
            listOf(
                "unknown host answer HELLO", "broken host answer VALUE", "broken host answer VALUE", "broken host answer MISSING",
                "broken host answer READY", "unknown host answer ",
            ),
            errors,
        )
    }
}
