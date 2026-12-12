package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.VideoNotification

/** DEC E5: runs [show] and logs a failure with event and video file to [log]; never throws. */
internal fun showSafely(log: System.Logger, notification: VideoNotification, show: () -> Unit) {
    try {
        show()
    } catch (e: Exception) {
        log.log(
            System.Logger.Level.WARNING, "Desktop notification {0} for {1} failed: {2}",
            notification.event, notification.videoFile, "${e.javaClass.simpleName}: ${e.message}",
        )
    }
}
