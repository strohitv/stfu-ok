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
    /** PS11 (DEC Q375 b): the control program's own `--stfuok.playlistservice.google.client-file`, handed on. */
    private val clientFile: Path? = null,
    private val launch: (List<String>) -> Unit = { command ->
        ProcessBuilder(command).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD).start()
    },
) {
    /** False when no service JAR is found. */
    fun start(folder: Path): Boolean {
        val found = jar() ?: return false
        val client = clientFile?.let { listOf("--stfuok.playlistservice.google.client-file=$it") }.orEmpty()
        launch(listOf(java.toString(), "-jar", found.toString(), "--stfuok.playlistservice.folder=$folder") + client)
        return true
    }
}
