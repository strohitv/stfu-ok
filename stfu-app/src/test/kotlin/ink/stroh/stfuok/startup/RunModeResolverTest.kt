package ink.stroh.stfuok.startup

import kotlin.test.Test
import kotlin.test.assertEquals

class RunModeResolverTest {

    @Test
    fun resolvesDesktopModeWithoutArguments() {
        assertEquals(RunMode.DESKTOP, RunModeResolver.resolve(emptyList()))
    }

    @Test
    fun resolvesDesktopModeForAnyArguments() {
        assertEquals(RunMode.DESKTOP, RunModeResolver.resolve(listOf("showreleasenotes", "--foo", "bar")))
    }
}
