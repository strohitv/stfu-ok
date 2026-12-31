package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** CS5 P2, DEC Q372 (a): a host that cannot be built is requirement 6, and it cannot start. */
class LegacyCSharpHostTest {

    private val host = LegacyCSharpHost({ throw IllegalStateException("error CS1002: ; expected") })

    @Test
    fun aHostThatCannotBeBuiltIsRequirementSix() {
        assertEquals(
            LegacyCSharpCheck.Missing(LegacyCSharpRequirement.DOTNET, "the C# host could not be built: error CS1002: ; expected"),
            host.check("C:\\stfu"),
        )
    }

    @Test
    fun aHostThatCannotBeBuiltDoesNotStart() {
        val error = runCatching { host.start("C:\\stfu", ScriptContext(emptyMap(), emptyList())) }.exceptionOrNull()

        assertEquals("the C# host could not be built: error CS1002: ; expected", error?.message)
    }
}
