package ink.stroh.stfuok.notifications

/** The title and the plain text of a desktop notification. */
data class DesktopMessage(val title: String, val text: String)

/**
 * Shows desktop notifications without making the caller wait (DEC E1, E5). [message] is built where the notification
 * is shown, and any failure goes to [failed] there; [show] never throws. False when the notifier is closing.
 */
fun interface DesktopNotifier {
    fun show(message: () -> DesktopMessage, failed: (Exception) -> Unit): Boolean
}

/** DEC E1: where nothing can be shown (headless JVM, no tray, no notification server). */
object NoOpNotifier : DesktopNotifier {
    override fun show(message: () -> DesktopMessage, failed: (Exception) -> Unit): Boolean = true
}
