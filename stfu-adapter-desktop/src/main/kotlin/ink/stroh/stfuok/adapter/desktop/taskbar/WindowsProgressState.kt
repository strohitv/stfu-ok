package ink.stroh.stfuok.adapter.desktop.taskbar

/**
 * What a Windows taskbar button's progress bar shows (DEC G2): off, or a bar in one of its states; [flag] is its
 * value for the Windows taskbar interface (TBPFLAG).
 */
enum class WindowsProgressState(val flag: Int) { OFF(0), NORMAL(2), INDETERMINATE(1), PAUSED(8), ERROR(4) }
