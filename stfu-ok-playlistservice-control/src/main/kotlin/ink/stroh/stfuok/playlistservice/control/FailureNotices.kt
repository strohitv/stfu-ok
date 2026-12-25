package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection
import ink.stroh.stfuok.playlistservice.client.TaskQuery
import ink.stroh.stfuok.playlistservice.window.ErrorTexts
import ink.stroh.stfuok.playlistservice.window.Ticker
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant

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
    private val show: (title: String, text: String) -> Unit,
) {
    private var lastCheck: Instant? = null

    fun start(ticker: Ticker): AutoCloseable {
        check()
        return ticker.every(PERIOD) { check() }
    }

    @Synchronized
    fun check() {
        val since = lastCheck ?: return run { lastCheck = clock.instant() }
        val connected = connection().getOrNull() ?: return
        val answer = clients(connected).tasks(TaskQuery(states = listOf(FAILED), changedAfter = since))
        val failures = (answer as? ClientResult.Success)?.value ?: return
        failures.sortedBy { it.changedAt }.take(AT_ONCE).forEach { task ->
            val error = task.lastError?.let { errors.taskError(it.code, it.detail) }.orEmpty()
            show(texts.text("notice.title"), texts.text("notice.text", task.videoTitle ?: task.videoId, task.playlistTitle ?: task.playlistId, error))
        }
        if (failures.size > AT_ONCE) show(texts.text("notice.title"), texts.text("notice.more", failures.size - AT_ONCE))
        lastCheck = failures.maxOfOrNull { it.changedAt }?.takeIf { it.isAfter(since) } ?: since
    }

    private companion object {
        const val FAILED = "FAILED"

        /** DEC Q318 (a): at most five notices at once, then one for the rest. */
        const val AT_ONCE = 5
        val PERIOD: Duration = Duration.ofSeconds(60)
    }
}
