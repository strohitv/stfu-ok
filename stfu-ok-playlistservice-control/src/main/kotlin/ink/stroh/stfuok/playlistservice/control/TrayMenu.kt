package ink.stroh.stfuok.playlistservice.control

/** DEC X8: the tray icon's menu; start, stop and the log folder only for the service on this computer (Q314 c). */
class TrayMenu(private val actions: Actions) {
    class Actions(val open: () -> Unit, val start: () -> Unit, val stop: () -> Unit, val logs: () -> Unit, val quit: () -> Unit)

    class Entry(val label: String, val enabled: Boolean, val action: () -> Unit)

    fun entries(texts: ControlTexts, localActions: Boolean): List<Entry> = listOf(
        Entry(texts.text("tray.open"), true, actions.open),
        Entry(texts.text("control.start"), localActions, actions.start),
        Entry(texts.text("control.stop"), localActions, actions.stop),
        Entry(texts.text("control.logs"), localActions, actions.logs),
        Entry(texts.text("close.quit"), true, actions.quit),
    )
}
