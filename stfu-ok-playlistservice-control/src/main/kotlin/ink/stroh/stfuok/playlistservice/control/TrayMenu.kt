package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.tray.TrayEntry

/** DEC X8: the tray icon's menu; start, stop and the log folder only for the service on this computer (Q314 c). */
class TrayMenu(private val actions: Actions) {
    class Actions(val open: () -> Unit, val start: () -> Unit, val stop: () -> Unit, val logs: () -> Unit, val quit: () -> Unit)

    fun entries(texts: ControlTexts, localActions: Boolean): List<TrayEntry> = listOf(
        TrayEntry(texts.text("tray.open"), true, actions.open),
        TrayEntry(texts.text("control.start"), localActions, actions.start),
        TrayEntry(texts.text("control.stop"), localActions, actions.stop),
        TrayEntry(texts.text("control.logs"), localActions, actions.logs),
        TrayEntry(texts.text("close.quit"), true, actions.quit),
    )
}
