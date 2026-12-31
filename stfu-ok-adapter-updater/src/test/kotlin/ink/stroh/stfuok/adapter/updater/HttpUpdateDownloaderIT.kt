package ink.stroh.stfuok.adapter.updater

import com.sun.net.httpserver.HttpServer
import ink.stroh.stfuok.core.port.outbound.DownloadResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.http.HttpClient
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Downloads into the "updates" folder (DEC Q129, J1, J8), from a local HTTP server; nothing leaves this machine. */
class HttpUpdateDownloaderIT {
    @TempDir
    lateinit var dataFolder: Path

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val base = "http://127.0.0.1:${server.address.port}"
    private val release = CountDownLatch(1)
    private var hold = false

    init {
        server.createContext("/") { exchange ->
            if (hold) release.await(10, TimeUnit.SECONDS)
            val (code, bytes) = when (exchange.requestURI.path) {
                "/download/stfu-ok-1.2.0-windows-x64.msi" -> 200 to ByteArray(300_000) { it.toByte() }
                else -> 404 to "not found".toByteArray()
            }
            exchange.sendResponseHeaders(code, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.executor = java.util.concurrent.Executors.newCachedThreadPool()
        server.start()
    }

    @AfterEach
    fun stop() = server.stop(0)

    private val now = Instant.parse("2026-12-13T12:00:00Z")
    private val folder by lazy { dataFolder.resolve("updates") }
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val reported = java.util.concurrent.LinkedBlockingQueue<Pair<String, DownloadResult>>()
    private val downloader by lazy {
        HttpUpdateDownloader(HttpClient.newHttpClient(), folder, worker::execute, { reported.add(Thread.currentThread().name to DownloadResult.Failed("marker")); it.run() }, Clock.fixed(now, ZoneOffset.UTC))
    }

    private fun download(location: String): DownloadResult {
        val results = java.util.concurrent.LinkedBlockingQueue<DownloadResult>()
        downloader.download(location) { results.add(it) }
        return results.poll(30, TimeUnit.SECONDS) ?: error("no result")
    }

    @Test
    fun theFileIsSavedUnderItsAssetNameInTheUpdatesFolder() {
        val result = download("$base/download/stfu-ok-1.2.0-windows-x64.msi")

        val file = folder.resolve("stfu-ok-1.2.0-windows-x64.msi")
        assertEquals(DownloadResult.Downloaded(file.toString()), result)
        assertEquals(300_000, Files.size(file))
        assertEquals(listOf(file), folder.listDirectoryEntries())
    }

    @Test
    fun theResultIsReportedThroughTheCoreExecutor() {
        download("$base/download/stfu-ok-1.2.0-windows-x64.msi")

        assertEquals(1, reported.size)
    }

    @Test
    fun anErrorStatusLeavesNoFile() {
        val result = download("$base/download/missing.msi")

        assertEquals(DownloadResult.Failed("the download answered 404"), result)
        assertEquals(emptyList(), folder.listDirectoryEntries())
    }

    @Test
    fun anUnreachableServerFails() {
        server.stop(0)

        val result = download("$base/download/stfu-ok-1.2.0-windows-x64.msi")

        assertTrue(result is DownloadResult.Failed && result.reason.startsWith("the download failed"), "$result")
    }

    @Test
    fun discardDeletesTheFile() {
        val file = (download("$base/download/stfu-ok-1.2.0-windows-x64.msi") as DownloadResult.Downloaded).file

        downloader.discard(file)

        assertFalse(Path.of(file).exists())
    }

    /** DEC Q129: one download at a time; a second one meanwhile fails at once. */
    @Test
    fun onlyOneDownloadRunsAtATime() {
        hold = true
        val first = java.util.concurrent.LinkedBlockingQueue<DownloadResult>()
        downloader.download("$base/download/stfu-ok-1.2.0-windows-x64.msi") { first.add(it) }

        val second = download("$base/download/stfu-ok-1.2.0-windows-x64.msi")
        release.countDown()

        assertEquals(DownloadResult.Failed("another update download is running"), second)
        assertTrue(first.poll(30, TimeUnit.SECONDS) is DownloadResult.Downloaded)
    }

    /** DEC J8: at start, downloads older than 7 days are deleted, newer ones kept. */
    @Test
    fun leftoversOlderThanSevenDaysAreRemoved() {
        Files.createDirectories(folder)
        val old = Files.writeString(folder.resolve("stfu-ok-1.0.0-windows-x64.msi"), "old")
        val recent = Files.writeString(folder.resolve("stfu-ok-1.1.0-windows-x64.msi"), "recent")
        Files.setLastModifiedTime(old, FileTime.from(now.minus(Duration.ofDays(8))))
        Files.setLastModifiedTime(recent, FileTime.from(now.minus(Duration.ofDays(6))))

        downloader.removeLeftovers()

        assertEquals(listOf(recent), folder.listDirectoryEntries())
    }
}
