package ink.stroh.stfuok.startup

import org.springframework.context.annotation.AnnotationConfigApplicationContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Closing the program (DEC H2): the Spring context closes first, then the JVM ends with its exit code. */
class ApplicationExitTest {
    @Test
    fun exitClosesTheContextThenEndsTheJvmWithCodeZero() {
        val context = AnnotationConfigApplicationContext().apply { refresh() }
        val halted = mutableListOf<Pair<Int, Boolean>>()

        ApplicationExit(context) { code -> halted += code to context.isActive }.exit()

        assertFalse(context.isActive)
        assertEquals(listOf(0 to false), halted)
    }
}
