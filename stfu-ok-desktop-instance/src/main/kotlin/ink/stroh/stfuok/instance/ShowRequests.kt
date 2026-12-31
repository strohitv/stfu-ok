package ink.stroh.stfuok.instance

/**
 * Hands "show" from the instance listener, which starts before Spring, to the main window (DEC Q229, X2); a request
 * before the window exists waits for it.
 */
class ShowRequests {
    private var target: (() -> Unit)? = null
    private var pending = false

    @Synchronized
    fun show() {
        target?.invoke() ?: run { pending = true }
    }

    @Synchronized
    fun bind(show: () -> Unit) {
        target = show
        if (pending) {
            pending = false
            show()
        }
    }

    companion object {
        /** The one of this process (main() and the context share it). */
        val PROCESS = ShowRequests()

        /** Keeps the instance lock referenced for the life of the process. */
        @Volatile
        var held: AutoCloseable? = null
    }
}
