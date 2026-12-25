package ink.stroh.stfuok.notifications

import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import java.util.concurrent.ExecutorService
import java.util.concurrent.RejectedExecutionException

/**
 * Notifications on Linux through org.freedesktop.Notifications (DEC E1, E4, E5) as [appName]: every call to [bus]
 * runs on [executor], one background thread, so the caller never waits for the session bus.
 */
class DBusNotifier(
    private val bus: NotificationsBus,
    private val executor: ExecutorService,
    private val appName: String,
) : DesktopNotifier {
    override fun show(message: () -> DesktopMessage, failed: (Exception) -> Unit): Boolean {
        try {
            executor.execute {
                try {
                    deliver(message())
                } catch (e: Exception) {
                    failed(e)
                }
            }
        } catch (_: RejectedExecutionException) {
            return false
        }
        return true
    }

    /** Asked once, on the background thread, at the first notification. */
    private val readsMarkup by lazy { MARKUP in bus.getCapabilities() }

    private fun deliver(message: DesktopMessage) {
        val body = if (readsMarkup) escape(message.text) else message.text
        bus.sendNotification(appName, UInt32(0), "", message.title, body, emptyList(), HINTS, EXPIRE_MILLIS)
    }

    private companion object {
        const val MARKUP = "body-markup"

        /** DEC E4: the old balloon stayed 10 s. */
        const val EXPIRE_MILLIS = 10_000

        /** Urgency 1 = normal (byte, specification "Urgency Levels"). */
        val HINTS: Map<String, Variant<*>> = mapOf("urgency" to Variant(1.toByte()))

        /** The body markup is a small XML subset (specification "Markup"): &, < and > must be written as entities. */
        fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}
