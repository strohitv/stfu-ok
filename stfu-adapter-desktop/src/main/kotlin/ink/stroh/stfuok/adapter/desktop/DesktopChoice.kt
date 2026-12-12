package ink.stroh.stfuok.adapter.desktop

/** Which adapter shows the desktop notifications on this system (DEC E1); [S] is the D-Bus session. */
sealed interface DesktopChoice<out S> {
    /** Linux: the notification server on the session bus. */
    data class DBus<S>(val session: S) : DesktopChoice<S>

    /** Windows and macOS: the system tray icon. */
    data object Tray : DesktopChoice<Nothing>

    /** Nothing can be shown; [reason] is logged once. */
    data class None(val reason: String) : DesktopChoice<Nothing>

    companion object {
        /**
         * Decides once at startup: a headless JVM shows nothing; Windows and macOS use the tray when it is supported;
         * every other system (Linux) uses D-Bus when [openBus] finds a notification server. Never the AWT tray on
         * Linux: it needs the old X11 tray protocol (DEC E1). Logs the choice to [log].
         */
        fun <S> choose(
            osName: String,
            headless: Boolean,
            traySupported: () -> Boolean,
            openBus: () -> Result<S>,
            log: System.Logger,
        ): DesktopChoice<S> {
            val os = osName.lowercase()
            val choice = when {
                headless -> None("headless JVM")
                os.startsWith("windows") || os.startsWith("mac") -> if (traySupported()) Tray else None("the system tray is not supported")
                else -> openBus().fold({ DBus(it) }, { None("no notification server on the session bus: ${it.message}") })
            }
            val text = when (choice) {
                is DBus -> "Desktop notifications through D-Bus (org.freedesktop.Notifications)"
                Tray -> "Desktop notifications from the system tray icon"
                is None -> "Desktop notifications are off: ${choice.reason}"
            }
            log.log(System.Logger.Level.INFO, "{0}", text)
            return choice
        }
    }
}
