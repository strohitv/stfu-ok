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

    /** When set, every call throws it after recording, like a broken adapter. */
    var throwing: RuntimeException? = null

    override fun setProgress(value: Double) {
        calls += "progress $value"
        throwing?.let { throw it }
        progress = value
    }

    override fun setState(state: TaskbarState) {
        calls += "state $state"
        throwing?.let { throw it }
        this.state = state
    }

    override fun clear() {
        calls += "clear"
        throwing?.let { throw it }
        state = null
        progress = null
    }
}
