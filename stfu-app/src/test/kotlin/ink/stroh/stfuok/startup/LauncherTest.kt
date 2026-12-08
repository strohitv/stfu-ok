package ink.stroh.stfuok.startup

import kotlin.test.Test
import kotlin.test.assertEquals

class LauncherTest {

    @Test
    fun mainForwardsAllArgumentsUnchanged() {
        var received: List<String>? = null

        Launcher.launch(arrayOf("showreleasenotes", "--x=1", "showreleasenotes", "")) { received = it.toList() }

        assertEquals(listOf("showreleasenotes", "--x=1", "showreleasenotes", ""), received)
    }
}
