package ink.stroh.stfuok.startup

import ink.stroh.stfuok.instance.SingleInstance

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229, X2: with two real processes, the second start finds the first and makes it show itself. */
class SingleInstanceIT {
    @TempDir
    lateinit var folder: Path

    @Test
    fun aSecondProcessShowsTheFirst() {
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val probe = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), InstanceProbe::class.java.name, folder.toString())
            .redirectErrorStream(true).start()
        val output = probe.inputReader()
        val first = output.readLine()

        val second = SingleInstance(folder).claim { }
        val after = output.readLine()
        probe.waitFor(30, TimeUnit.SECONDS)

        assertEquals(listOf("holding", null, "shown"), listOf(first, second, after))
    }
}
