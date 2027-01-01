package ink.stroh.stfuok.core.port.outbound

/**
 * Outbound port: the upload progress on the taskbar, dock or launcher icon (spec/08). One adapter per platform,
 * chosen at startup, plus a no-op fallback; an unsupported or failing feature never throws (adapter contract).
 */
interface TaskbarProgressPort {
    /** 0.0 to 1.0. */
    fun setProgress(value: Double)

    fun setState(state: TaskbarState)

    fun clear()
}

enum class TaskbarState { NONE, NORMAL, INDETERMINATE, PAUSED, ERROR }
