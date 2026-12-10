package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** What binds the fallback file to one machine and one OS user (DEC Q90). */
data class MachineIdentity(val machineId: String, val userName: String) {
    companion object {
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
