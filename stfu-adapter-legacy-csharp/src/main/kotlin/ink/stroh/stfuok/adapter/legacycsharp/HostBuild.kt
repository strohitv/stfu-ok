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
    /** The app's build (DEC Q372 a): the host's source from the resources, compiled with [csc]. */
    constructor(folder: Path, csc: Path = DEFAULT_CSC) : this(folder, hostSource(), cscCompiler(csc))

    /** The built host, compiled first when needed; a failed compile is an error with the compiler's messages. */
    @Synchronized
    fun hostExe(): Path {
        val exe = folder.resolve(HOST_NAME)
        val hashFile = folder.resolve("$HOST_NAME.sha256")
        val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8)))
        if (Files.isRegularFile(exe) && Files.isRegularFile(hashFile) && Files.readString(hashFile) == hash) return exe
        Files.createDirectories(folder)
        val sourceFile = Files.writeString(folder.resolve(SOURCE_NAME), source)
        val built = Files.createDirectories(folder.resolve("build")).resolve(HOST_NAME)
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

        /** The csc.exe of .NET Framework 4 (C# 5), part of every Windows 10 and 11, as in CI (DEC Q369). */
        val DEFAULT_CSC: Path
            get() = Path.of(System.getenv("WINDIR") ?: "C:\\Windows", "Microsoft.NET", "Framework64", "v4.0.30319", "csc.exe")

        private fun hostSource(): String =
            checkNotNull(HostBuild::class.java.getResourceAsStream(SOURCE_NAME)) { "$SOURCE_NAME is not in the resources" }
                .use { String(it.readAllBytes(), Charsets.UTF_8) }

        /** Compiles a source into an exe; a missing csc.exe or a failed compile is an error with its messages. */
        private fun cscCompiler(csc: Path): (Path, Path) -> Unit = { source, out ->
            check(Files.isRegularFile(csc)) { "no csc.exe of .NET Framework 4 at $csc" }
            val process = ProcessBuilder("$csc", "/nologo", "/target:exe", "/out:$out", "$source").redirectErrorStream(true).start()
            val messages = process.inputStream.bufferedReader().readText().trim()
            check(process.waitFor() == 0) { "csc failed: $messages" }
        }
    }
}
