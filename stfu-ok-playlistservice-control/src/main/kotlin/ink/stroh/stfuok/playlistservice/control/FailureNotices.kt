package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.Ticker
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Properties

/**
 * DEC Q303 (a), Q318 (a): while the program runs (also in the tray) it asks the service every 60 s for the tasks that
 * failed since the last check and shows one desktop notice per task through [show]. The first check only sets the
 * starting point, so old failures are not shown.
 */
class FailureNotices(
    private val texts: ControlTexts,
    private val errors: ErrorTexts,
    private val folder: Path,
    private val clock: Clock,
    private val connection: () -> Result<PlaylistServiceConnection>,
    private val clients: (PlaylistServiceConnection) -> PlaylistServiceClient,
    private val log: System.Logger = System.getLogger(FailureNotices::class.java.name),
    /** DEC Q318: the setting; switched off nothing is asked. */
    private val enabled: () -> Boolean = { true },
    private val show: (title: String, text: String) -> Unit,
) {
    /** One log line per time the service cannot be asked, not one per minute. */
    private var failing = false

    /** DEC Q318 (a): the time of the last check, kept in notices.properties, so a restart repeats nothing. */
    private val stateFile = folder.resolve(STATE_FILE)
    private var lastCheck: Instant? = readLastCheck()

    private fun readLastCheck(): Instant? = runCatching {
        Properties().apply { Files.newBufferedReader(stateFile).use(::load) }.getProperty(LAST_CHECK)?.let(Instant::parse)
    }.getOrNull()

    private fun storeLastCheck(time: Instant) {
        lastCheck = time
        Files.createDirectories(folder)
        Files.newBufferedWriter(stateFile).use { Properties().apply { setProperty(LAST_CHECK, time.toString()) }.store(it, null) }
    }

    fun start(ticker: Ticker): AutoCloseable {
        check()
        return ticker.every(PERIOD) { check() }
    }

    @Synchronized
    fun check() {
        if (!enabled()) return
        val since = lastCheck ?: return storeLastCheck(clock.instant())
        val answer = connection().fold(
            { clients(it).tasks(TaskQuery(states = listOf(FAILED), changedAfter = since)) },
            { return failed(it.message.orEmpty()) },
        )
        val failures = when (answer) {
            is ClientResult.Success -> answer.value
            is ClientResult.Failure -> return failed(answer.error.toString())
        }
        failing = false
        failures.sortedBy { it.changedAt }.take(AT_ONCE).forEach { task ->
            val error = task.lastError?.let { errors.taskError(it.code, it.detail) }.orEmpty()
            show(texts.text("notice.title"), texts.text("notice.text", task.videoTitle ?: task.videoId, task.playlistTitle ?: task.playlistId, error))
        }
        if (failures.size > AT_ONCE) show(texts.text("notice.title"), texts.text("notice.more", failures.size - AT_ONCE))
        failures.maxOfOrNull { it.changedAt }?.takeIf { it.isAfter(since) }?.let(::storeLastCheck)
    }

    private fun failed(reason: String) {
        if (!failing) log.log(System.Logger.Level.WARNING, "The failed tasks could not be read: {0}", reason)
        failing = true
    }

    private companion object {
        const val FAILED = "FAILED"
        const val STATE_FILE = "notices.properties"
        const val LAST_CHECK = "lastCheck"

        /** DEC Q318 (a): at most five notices at once, then one for the rest. */
        const val AT_ONCE = 5
        val PERIOD: Duration = Duration.ofSeconds(60)
    }
}
