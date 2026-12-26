package ink.stroh.stfuok.adapter.ui.run

import javafx.scene.control.CheckMenuItem
import javafx.scene.control.Menu
import javafx.scene.control.MenuItem

/** The entries of the main window's menu "Uploads" that act on the run controls (KB2 P1, P4). */
class UploadsMenu(
    val addVideos: MenuItem,
    val clearQueue: MenuItem,
    /** "Warteschlange starten" or "Warteschlange stoppen", one entry (KB2 P2). */
    val queue: MenuItem,
    val finish: MenuItem,
    /** "AutoUploader starten" or "AutoUploader stoppen", one entry (KB2 P2). */
    val autoUploader: MenuItem,
    val startTimes: MenuItem,
    val all: MenuItem,
    val programs: MenuItem,
    val cancelShutdown: MenuItem,
    /** "Am Ende": its radio entries are made from the end actions. */
    val endAction: Menu,
    val waitForPrograms: CheckMenuItem,
)
