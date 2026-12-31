package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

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

    @Test
    fun onWindowsTheMachineIdIsTheMachineGuidFromTheRegistry() {
        val commands = mutableListOf<List<String>>()
        val output = "\r\nHKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Cryptography\r\n" +
            "    MachineGuid    REG_SZ    5f1d2c3b-aaaa-bbbb-cccc-0123456789ab\r\n\r\n"

        val identity = MachineIdentity.current("Windows 11", "Marco", emptyList()) { commands += it; output }

        assertEquals(MachineIdentity("5f1d2c3b-aaaa-bbbb-cccc-0123456789ab", "Marco"), identity)
        assertEquals(listOf(listOf("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")), commands)
    }

    @Test
    fun onMacOsTheMachineIdIsThePlatformUuid() {
        val commands = mutableListOf<List<String>>()
        val output = """
            +-o MacBookPro18,3  <class IOPlatformExpertDevice, id 0x100000245, registered, matched, active, busy 0 (0 ms), retain 34>
                {
                  "IOPlatformSerialNumber" = "C02XXXXXXXXX"
                  "IOPlatformUUID" = "A1B2C3D4-1111-2222-3333-444455556666"
                }
        """.trimIndent()

        val identity = MachineIdentity.current("Mac OS X", "marco", emptyList()) { commands += it; output }

        assertEquals(MachineIdentity("A1B2C3D4-1111-2222-3333-444455556666", "marco"), identity)
        assertEquals(listOf(listOf("ioreg", "-rd1", "-c", "IOPlatformExpertDevice")), commands)
    }

    @Test
    fun withoutAMachineIdTheIdentityFailsWithTheReason() {
        val blank = Files.writeString(folder.resolve("blank-machine-id"), "\n")
        val failingCommand: (List<String>) -> String = { throw java.io.IOException("reg not found") }
        val cases = listOf(
            { MachineIdentity.current("Linux", "marco", listOf(folder.resolve("missing")), noCommands) },
            { MachineIdentity.current("Linux", "marco", listOf(blank), noCommands) },
            { MachineIdentity.current("Windows 11", "marco", emptyList()) { "ERROR: nothing found" } },
            { MachineIdentity.current("Windows 11", "marco", emptyList(), failingCommand) },
            { MachineIdentity.current("Mac OS X", "marco", emptyList()) { "" } },
        )

        val messages = cases.map { assertFailsWith<CredentialStoreException> { it() }.message }

        assertEquals(
            listOf("Linux", "Linux", "Windows 11", "Windows 11", "Mac OS X").map { "No machine id found on $it" },
            messages,
        )
    }

    /** Windows and macOS read the id from a command (reg, ioreg); here the JVM itself stands in for it, on every OS. */
    @Test
    fun aCommandsOutputIsRead() {
        val java = ProcessHandle.current().info().command().orElseThrow()

        val output = MachineIdentity.runCommand(listOf(java, "-version"))

        assertTrue("version" in output, output)
    }
}
