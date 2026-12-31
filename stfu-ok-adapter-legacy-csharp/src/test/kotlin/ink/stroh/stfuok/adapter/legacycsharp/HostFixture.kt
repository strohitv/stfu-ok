package ink.stroh.stfuok.adapter.legacycsharp

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.HexFormat
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile

/**
 * CS4 P3-P5: the host compiled with the .NET Framework's csc.exe, and a folder laid out like an old installation, with
 * the Roslyn 1.3.2 DLLs from pinned NuGet packages and a stand-in STFU.Lib.Youtube.Automation.dll of our own.
 */
object HostFixture {
    private const val STANDARD_FUNCTIONS = "STFU.Lib.Youtube.Automation.dll"

    /** A NuGet package, the DLL taken from it, and its pinned SHA-256. */
    data class Package(val id: String, val version: String, val dll: String, val sha256: String) {
        val file get() = "$id.$version.nupkg"
    }

    val PACKAGES = listOf(
        Package("microsoft.codeanalysis.common", "1.3.2", "lib/net45/Microsoft.CodeAnalysis.dll", "e0885b0a0a32f45d9e49af42a2e8b75db61dd4da1c3ef69222ebbdfa09b957cf"),
        Package("microsoft.codeanalysis.csharp", "1.3.2", "lib/net45/Microsoft.CodeAnalysis.CSharp.dll", "f23dfc0487ef1f5e82aa7fd6b8fa784c3cfb79ee7dded934cd9abfe5324ff803"),
        Package("microsoft.codeanalysis.scripting.common", "1.3.2", "lib/dotnet/Microsoft.CodeAnalysis.Scripting.dll", "8fe2ea462c44e47823c2cc389cd7d0fd126bbfa7dcf651833ae0ff4dd2c5505d"),
        Package("microsoft.codeanalysis.csharp.scripting", "1.3.2", "lib/dotnet/Microsoft.CodeAnalysis.CSharp.Scripting.dll", "87d01f7ed3a3410d78148ac6c8fecdd82cf169f6a0b6c84d5236b855b60d41a0"),
        Package(
            "system.collections.immutable", "1.3.1", "lib/portable-net45%2Bwin8%2Bwp8%2Bwpa81/System.Collections.Immutable.dll",
            "6ab78646afdd3b4f0a871896b802be71602339662db81d51f731972ef22ac19c",
        ),
        Package("system.reflection.metadata", "1.4.1", "lib/portable-net45%2Bwin8/System.Reflection.Metadata.dll", "bbffc7f7a1f5895c444381b96e29c7114f94c1e138551b6c9c0afb767c6934a4"),
    )

    /** The file name of the built host. */
    const val HOST_NAME = "stfu-ok-legacy-csharp-host.exe"

    /** Maven's output folder of the module whose tests run (they run with the module as the working directory). */
    private val target: Path = Path.of("target").toAbsolutePath()

    /** The host, compiled once from its source in the resources (CS5 P2). */
    val hostExe: Path by lazy { compile(sources("src/main/resources/ink/stroh/stfuok/adapter/legacycsharp"), target.resolve("legacy-csharp-host").resolve(HOST_NAME), "exe") }

    /**
     * Our own STFU.Lib.Youtube.Automation.dll with the shape of the old one (analysis/17 1.2), from the test resources,
     * so that other modules' tests can lay out an installation too (CS7b P6).
     */
    private val standardFunctions: Path by lazy {
        val source = checkNotNull(HostFixture::class.java.getResourceAsStream("stand-in/StandardFunctions.cs")) { "the stand-in's source is missing" }
        compileLibrary(source.use { String(it.readAllBytes(), Charsets.UTF_8) }, target.resolve("legacy-csharp-stand-in").resolve(STANDARD_FUNCTIONS))
    }

    /** Lays out [root] like an old installation: the program, and in lib the six DLLs and the stand-in; gives [root]. */
    fun installation(root: Path): Path {
        Files.createFile(root.resolve("STFU.AutoUploader.exe"))
        val lib = Files.createDirectories(root.resolve("lib"))
        PACKAGES.forEach { pkg ->
            ZipFile(nugetPackage(pkg, target.resolve("nuget")).toFile()).use { zip ->
                val entry = checkNotNull(zip.getEntry(pkg.dll)) { "${pkg.file} has no ${pkg.dll}" }
                zip.getInputStream(entry).use { Files.copy(it, lib.resolve(pkg.dll.substringAfterLast('/'))) }
            }
        }
        Files.copy(standardFunctions, lib.resolve(STANDARD_FUNCTIONS))
        return root
    }

    /** The host processes started by this JVM that still run. */
    private fun hosts() = ProcessHandle.current().children().filter { it.info().command().orElse("").endsWith(HOST_NAME) }

    fun hostsLeft(): Long = hosts().count()

    /**
     * A host that hangs blocks a test's read, which a timeout cannot interrupt; ending it ends the read. It waits for the
     * end, since a running host keeps the files of the test folder open on Windows.
     */
    fun endLeftoverHosts() = hosts().forEach { host ->
        host.destroyForcibly()
        host.onExit().get(10, TimeUnit.SECONDS)
    }

    /** Compiles the C# [source] into the library [out], for the stand-ins of single tests. */
    fun compileLibrary(source: String, out: Path): Path {
        val file = Files.createTempFile("stand-in", ".cs")
        Files.writeString(file, source)
        return compile(listOf(file), out, "library").also { Files.delete(file) }
    }

    private fun sources(folder: String): List<Path> = Files.list(Path.of(folder)).use { files -> files.filter { "$it".endsWith(".cs") }.sorted().toList() }

    /** Compiles [sources] with the csc.exe of .NET Framework 4 (C# 5), as the host is built (DEC Q369). */
    private fun compile(sources: List<Path>, out: Path, kind: String): Path {
        val csc = Path.of(System.getenv("WINDIR"), "Microsoft.NET", "Framework64", "v4.0.30319", "csc.exe")
        Files.createDirectories(out.parent)
        val process = ProcessBuilder(listOf("$csc", "/nologo", "/target:$kind", "/out:$out") + sources.map { "${it.toAbsolutePath()}" })
            .redirectErrorStream(true).start()
        val messages = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "csc failed for $out: $messages" }
        return out
    }

    /** The package file in [cache], downloaded from nuget.org when missing; its hash must be the pinned one. */
    fun nugetPackage(pkg: Package, cache: Path): Path {
        val file = Files.createDirectories(cache).resolve(pkg.file)
        if (!Files.exists(file)) download("https://api.nuget.org/v3-flatcontainer/${pkg.id}/${pkg.version}/${pkg.file}", file)
        check(sha256(file) == pkg.sha256) { "${pkg.file} has another SHA-256 than the pinned one" }
        return file
    }

    private fun download(url: String, file: Path) {
        val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
        val partial = file.resolveSibling("${file.fileName}.part")
        val response = client.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofFile(partial))
        check(response.statusCode() == 200) { "$url gave HTTP ${response.statusCode()}" }
        Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun sha256(file: Path): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)))
}
