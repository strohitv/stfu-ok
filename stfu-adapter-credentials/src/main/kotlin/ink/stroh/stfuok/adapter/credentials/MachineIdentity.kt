package ink.stroh.stfuok.adapter.credentials

import java.nio.file.Files
import java.nio.file.Path

/** What binds the fallback file to one machine and one OS user (DEC Q90). */
data class MachineIdentity(val machineId: String, val userName: String) {
    companion object {
        /** [linuxIdFiles] are tried in order (systemd, then D-Bus); [run] runs a command and gives its output. */
        fun current(osName: String, userName: String, linuxIdFiles: List<Path>, run: (List<String>) -> String): MachineIdentity {
            val id = linuxIdFiles.firstOrNull(Files::isRegularFile)?.let { Files.readString(it).trim() }
            return MachineIdentity(id!!, userName)
        }
    }
}
