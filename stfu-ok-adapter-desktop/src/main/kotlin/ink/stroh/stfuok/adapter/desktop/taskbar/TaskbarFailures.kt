package ink.stroh.stfuok.adapter.desktop.taskbar

/** The value a taskbar can show: 0..1, NaN as 0 (DEC G6). */
internal fun clamped(value: Double): Double = if (value.isNaN()) 0.0 else value.coerceIn(0.0, 1.0)

/**
 * Runs taskbar calls so that none throws (spec/08, DEC G6): a failure is logged at WARNING once, and again only
 * after a call worked in between.
 */
internal class TaskbarFailures(private val log: System.Logger) {
    @Volatile
    private var failing = false

    fun guard(what: String, call: () -> Unit) {
        try {
            call()
            failing = false
        } catch (e: Exception) {
            if (!failing) log.log(System.Logger.Level.WARNING, "Taskbar progress failed ({0}): {1}", what, e.toString())
            failing = true
        } catch (e: LinkageError) {
            if (!failing) log.log(System.Logger.Level.WARNING, "Taskbar progress failed ({0}): {1}", what, e.toString())
            failing = true
        }
    }
}
