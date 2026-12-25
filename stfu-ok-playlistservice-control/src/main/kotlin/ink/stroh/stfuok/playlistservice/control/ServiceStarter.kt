package ink.stroh.stfuok.playlistservice.control

import java.lang.ProcessBuilder.Redirect
import java.nio.file.Path

/**
 * DEC Q315 (a): starts the service on this computer as a separate process with the same Java ([java]); it keeps
 * running when the control program ends and writes its own log. [jar] finds the service JAR (Q316).
 */
class ServiceStarter(
    private val java: Path = Path.of(System.getProperty("java.home"), "bin", "java"),
    private val jar: () -> Path?,
    private val launch: (List<String>) -> Unit = { command ->
        ProcessBuilder(command).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD).start()
    },
) {
    /** False when no service JAR is found. */
    fun start(folder: Path): Boolean {
        val found = jar() ?: return false
        launch(listOf(java.toString(), "-jar", found.toString(), "--stfu.playlistservice.folder=$folder"))
        return true
    }
}
