package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.core.port.outbound.DesktopNotificationPort
import ink.stroh.stfuok.core.port.outbound.NotificationResult
import ink.stroh.stfuok.core.port.outbound.VideoNotification
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import java.util.concurrent.ExecutorService

/**
 * Desktop notifications on Linux through org.freedesktop.Notifications (DEC E1, E4, E5): every call to [bus] runs
 * on [executor], one background thread, so the core never waits for the session bus.
 */
class DBusDesktopNotifications(
    private val bus: NotificationsBus,
    private val executor: ExecutorService,
    private val log: System.Logger = System.getLogger(DBusDesktopNotifications::class.java.name),
) : DesktopNotificationPort {

    override fun show(notification: VideoNotification): NotificationResult {
        executor.execute { safely(notification) }
        return NotificationResult.Done
    }

    /** Asked once, on the background thread, at the first notification. */
    private val readsMarkup by lazy { MARKUP in bus.getCapabilities() }

    /** DEC E5: a failure is logged with event and video file and never thrown. */
    private fun safely(notification: VideoNotification) {
        try {
            deliver(notification)
        } catch (e: RuntimeException) {
            log.log(
                System.Logger.Level.WARNING, "Desktop notification {0} for {1} failed: {2}",
                notification.event, notification.videoFile, "${e.javaClass.simpleName}: ${e.message}",
            )
        }
    }

    private fun deliver(notification: VideoNotification) {
        val text = DesktopTexts.of(notification)
        val body = if (readsMarkup) escape(text.text) else text.text
        bus.sendNotification(APP_NAME, UInt32(0), "", text.title, body, emptyList(), HINTS, EXPIRE_MILLIS)
    }

    private companion object {
        const val APP_NAME = "stfu-ok"
        const val MARKUP = "body-markup"

        /** DEC E4: the old balloon stayed 10 s. */
        const val EXPIRE_MILLIS = 10_000

        /** Urgency 1 = normal (byte, specification "Urgency Levels"). */
        val HINTS: Map<String, Variant<*>> = mapOf("urgency" to Variant(1.toByte()))

        /** The body markup is a small XML subset (specification "Markup"): &, < and > must be written as entities. */
        fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}
