package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState

/** Records the taskbar calls as "state NORMAL", "progress 0.25" and "clear". */
class FakeTaskbarProgress : TaskbarProgressPort {
    val calls = mutableListOf<String>()

    /** What the taskbar shows now; null when cleared or never set. */
    var state: TaskbarState? = null
        private set
    var progress: Double? = null
        private set

    override fun setProgress(value: Double) {
        calls += "progress $value"
        progress = value
    }

    override fun setState(state: TaskbarState) {
        calls += "state $state"
        this.state = state
    }

    override fun clear() {
        calls += "clear"
        state = null
        progress = null
    }
}
