package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.run.RunControlModel
import ink.stroh.stfuok.tray.TrayEntry

/**
 * The tray icon's menu (DEC X8, Q345 a), read each time it is built: "Fenster anzeigen", the three start/stop pairs of
 * the run controls (each one entry whose text follows the state, as in the Uploads menu, KB2 P2) and "Beenden".
 */
class AppTrayMenu(private val messages: UiMessages, private val model: RunControlModel, private val open: () -> Unit, private val quit: () -> Unit) {
    fun entries(): List<TrayEntry> {
        val queueRuns = model.canStopQueue.get()
        val watching = model.canStopAutoUploader.get()
        return listOf(
            TrayEntry(messages.text("tray.open"), true, open),
            TrayEntry(model.allText.get(), model.canAll.get()) { model.all() },
            TrayEntry(messages.text(if (queueRuns) "run.queue.stop" else "run.queue.start"), queueRuns || model.canStartQueue.get()) { model.toggleQueue() },
            TrayEntry(messages.text(if (watching) "run.autoUploader.stop" else "run.autoUploader.start"), watching || model.canStartAutoUploader.get()) { model.toggleAutoUploader() },
            TrayEntry(messages.text("menu.file.quit"), true, quit),
        )
    }
}
