package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.VideoNotification

/** DEC E5: logs a failed notification with event and video file to [log]. */
internal fun logFailure(log: System.Logger, notification: VideoNotification, e: Exception) = log.log(
    System.Logger.Level.WARNING, "Desktop notification {0} for {1} failed: {2}",
    notification.event, notification.videoFile, "${e.javaClass.simpleName}: ${e.message}",
)
