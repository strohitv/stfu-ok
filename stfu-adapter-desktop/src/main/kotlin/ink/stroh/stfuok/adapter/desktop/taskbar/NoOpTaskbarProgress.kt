package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState

/** Shows nothing: headless run modes and systems without taskbar progress (spec/08, DEC G5). */
object NoOpTaskbarProgress : TaskbarProgressPort {
    override fun setProgress(value: Double) = Unit

    override fun setState(state: TaskbarState) = Unit

    override fun clear() = Unit
}
