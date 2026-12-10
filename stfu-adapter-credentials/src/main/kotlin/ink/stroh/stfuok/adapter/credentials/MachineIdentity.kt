package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/** What binds the fallback file to one machine and one OS user (DEC Q90). */
data class MachineIdentity(val machineId: String, val userName: String) {
    companion object {
        fun ofThisMachine(): MachineIdentity = current(
            System.getProperty("os.name"),
            System.getProperty("user.name"),
            listOf(Path.of("/etc/machine-id"), Path.of("/var/lib/dbus/machine-id")),
            ::runCommand,
        )

        /** The command's standard output; it must end within 10 seconds. */
        private fun runCommand(command: List<String>): String {
            val process = ProcessBuilder(command).redirectErrorStream(true).redirectInput(ProcessBuilder.Redirect.DISCARD).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                throw IOException("$command did not end")
            }
            return output
        }

        /** [linuxIdFiles] are tried in order (systemd, then D-Bus); [run] runs a command and gives its output. */
        fun current(osName: String, userName: String, linuxIdFiles: List<Path>, run: (List<String>) -> String): MachineIdentity {
            val id = try {
                machineId(osName, linuxIdFiles, run)
            } catch (failure: IOException) {
                throw CredentialStoreException("No machine id found on $osName", failure)
            }
            if (id.isNullOrBlank()) throw CredentialStoreException("No machine id found on $osName")
            return MachineIdentity(id, userName)
        }

        private fun machineId(osName: String, linuxIdFiles: List<Path>, run: (List<String>) -> String): String? =
            when {
                osName.startsWith("Windows") -> REGISTRY_GUID.find(run(REGISTRY_QUERY))?.groupValues?.get(1)
                osName.startsWith("Mac") -> PLATFORM_UUID.find(run(PLATFORM_QUERY))?.groupValues?.get(1)
                else -> linuxIdFiles.firstOrNull(Files::isRegularFile)?.let { Files.readString(it).trim() }
            }

        private val REGISTRY_QUERY = listOf("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")
        private val PLATFORM_QUERY = listOf("ioreg", "-rd1", "-c", "IOPlatformExpertDevice")
        private val PLATFORM_UUID = Regex(""""IOPlatformUUID"\s*=\s*"([^"]+)"""")
        private val REGISTRY_GUID = Regex("""MachineGuid\s+REG_SZ\s+(\S+)""")
    }
}
