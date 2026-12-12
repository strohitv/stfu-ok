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
        executor.execute { deliver(notification) }
        return NotificationResult.Done
    }

    private fun deliver(notification: VideoNotification) {
        val text = DesktopTexts.of(notification)
        bus.sendNotification(APP_NAME, UInt32(0), "", text.title, text.text, emptyList(), HINTS, EXPIRE_MILLIS)
    }

    private companion object {
        const val APP_NAME = "stfu-ok"

        /** DEC E4: the old balloon stayed 10 s. */
        const val EXPIRE_MILLIS = 10_000

        /** Urgency 1 = normal (byte, specification "Urgency Levels"). */
        val HINTS: Map<String, Variant<*>> = mapOf("urgency" to Variant(1.toByte()))
    }
}
