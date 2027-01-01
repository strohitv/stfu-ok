package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q317: the control program's own folder, "stfu-ok-playlistservice-control" in the application data, or the one
 * given with `--stfuok.control.folder=`. It holds control.properties, the notices' state and the logs.
 */
object ControlFolder {
    const val NAME = "stfu-ok-playlistservice-control"
    private const val ARGUMENT = "--stfuok.control.folder="

    fun of(args: Array<String>, osName: String, home: String, env: Map<String, String>): Path =
        args.firstOrNull { it.startsWith(ARGUMENT) }?.removePrefix(ARGUMENT)?.takeIf { it.isNotBlank() }?.let { Path.of(it.trim()) }
            ?: ApplicationDataDirectory.of(osName, home, env).resolve(NAME)

    fun ensure(folder: Path): Path = Files.createDirectories(folder)
}
