package ink.stroh.stfuok.adapter.credentials

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals

class MachineIdentityTest {

    @TempDir
    lateinit var folder: Path

    private val noCommands: (List<String>) -> String = { error("no command expected: $it") }

    @Test
    fun onLinuxTheMachineIdComesFromTheFirstMachineIdFileThatExists() {
        val missing = folder.resolve("etc-machine-id")
        val dbus = Files.writeString(folder.resolve("dbus-machine-id"), "0f1e2d3c4b5a69788796a5b4c3d2e1f0\n")

        val identity = MachineIdentity.current("Linux", "marco", listOf(missing, dbus), noCommands)

        assertEquals(MachineIdentity("0f1e2d3c4b5a69788796a5b4c3d2e1f0", "marco"), identity)
    }
}
