package ink.stroh.stfuok.notifications

/**
 * Notifications from a tray icon on Windows and macOS (DEC E1, E3, E5): the icon with [tooltip] is added at the first
 * notification and stays; all tray work is handed to [dispatch] (the AWT event thread).
 */
class TrayNotifier(
    private val tray: Tray,
    private val dispatch: (Runnable) -> Unit,
    private val tooltip: String,
) : DesktopNotifier {
    /** Only touched on the event thread. */
    private var iconAdded = false

    override fun show(message: () -> DesktopMessage, failed: (Exception) -> Unit): Boolean {
        dispatch(
            Runnable {
                try {
                    if (!iconAdded) {
                        tray.addIcon(tooltip)
                        iconAdded = true
                    }
                    val shown = message()
                    tray.display(shown.title, shown.text)
                } catch (e: Exception) {
                    failed(e)
                }
            },
        )
        return true
    }
}
