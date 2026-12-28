package ink.stroh.stfuok.adapter.legacycsharp

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.HexFormat

/**
 * DEC Q372 (a), CS5 P2: compiles the host from [source] into [folder] with [compiler] the first time it is needed,
 * and again only when the source's SHA-256 changes; one build at a time.
 */
class HostBuild internal constructor(
    private val folder: Path,
    private val source: String,
    private val compiler: (source: Path, out: Path) -> Unit,
) {
    /** The built host, compiled first when needed; a failed compile is an error with the compiler's messages. */
    @Synchronized
    fun hostExe(): Path {
        val exe = folder.resolve(HOST_NAME)
        val hashFile = folder.resolve("$HOST_NAME.sha256")
        val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8)))
        if (Files.isRegularFile(exe) && Files.isRegularFile(hashFile) && Files.readString(hashFile) == hash) return exe
        Files.createDirectories(folder)
        val sourceFile = Files.writeString(folder.resolve(SOURCE_NAME), source)
        val built = folder.resolve("$HOST_NAME.new")
        Files.deleteIfExists(built)
        try {
            compiler(sourceFile, built)
        } catch (e: RuntimeException) {
            Files.deleteIfExists(built)
            throw e
        }
        Files.move(built, exe, StandardCopyOption.REPLACE_EXISTING)
        Files.writeString(hashFile, hash)
        return exe
    }

    companion object {
        const val HOST_NAME = "stfu-ok-legacy-csharp-host.exe"
        private const val SOURCE_NAME = "LegacyCSharpHost.cs"
    }
}
