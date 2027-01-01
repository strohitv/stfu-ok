package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.DownloadResult
import ink.stroh.stfuok.core.port.outbound.UpdateDownloader
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.io.path.deleteIfExists
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.listDirectoryEntries

/**
 * Downloads an update into [folder] ("updates" in the app data folder, DEC Q129) under its asset name, first into a
 * ".part" file; one download at a time. The work runs on [worker] and the result is reported on [core] (DEC J1).
 * A download has no total time limit; the client's connect timeout applies.
 */
class HttpUpdateDownloader(
    private val http: HttpClient,
    /** "updates" in the app data folder (DEC Q129). */
    val folder: Path,
    private val worker: (Runnable) -> Unit,
    private val core: (Runnable) -> Unit,
    private val clock: Clock = Clock.systemUTC(),
) : UpdateDownloader {
    private val busy = AtomicBoolean(false)

    override fun download(location: String, done: (DownloadResult) -> Unit) {
        if (!busy.compareAndSet(false, true)) return done(DownloadResult.Failed("another update download is running"))
        worker(Runnable {
            val result = try {
                fetch(location)
            } finally {
                busy.set(false)
            }
            core(Runnable { done(result) })
        })
    }

    private fun fetch(location: String): DownloadResult {
        val name = URI.create(location).path.substringAfterLast('/')
        Files.createDirectories(folder)
        val target = folder.resolve(name)
        val part = folder.resolve("$name.part")
        return try {
            val request = HttpRequest.newBuilder(URI.create(location)).header("User-Agent", GitHubReleaseSource.USER_AGENT).GET().build()
            val response = http.send(request, HttpResponse.BodyHandlers.ofFile(part))
            if (response.statusCode() != 200) {
                part.deleteIfExists()
                return DownloadResult.Failed("the download answered ${response.statusCode()}")
            }
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING)
            DownloadResult.Downloaded(target.toString())
        } catch (e: IOException) {
            part.deleteIfExists()
            DownloadResult.Failed("the download failed: ${e.javaClass.simpleName}: ${e.message}")
        } catch (e: InterruptedException) {
            part.deleteIfExists()
            Thread.currentThread().interrupt()
            DownloadResult.Failed("the download was interrupted")
        }
    }

    override fun discard(file: String) {
        Path.of(file).deleteIfExists()
    }

    /** DEC J8: called at start; removes downloads older than 7 days. */
    fun removeLeftovers() {
        if (!Files.isDirectory(folder)) return
        val limit = clock.instant().minus(KEEP)
        folder.listDirectoryEntries().filter { it.getLastModifiedTime().toInstant().isBefore(limit) }.forEach { it.deleteIfExists() }
    }

    private companion object {
        val KEEP: Duration = Duration.ofDays(7)
    }
}
