package ink.stroh.stfuok.instance

import java.nio.file.Path

/**
 * One running app per data folder (DEC Q229, X2): [claim] takes the lock and listens for "show", or, when another
 * instance holds it, tells that one to show its window and gives null.
 */
class SingleInstance(private val folder: Path) {
    fun claim(onShow: () -> Unit): AutoCloseable? {
        val held = InstanceLock(folder).tryAcquire()
        if (held == null) {
            InstanceChannel.send(folder, InstanceChannel.SHOW)
            return null
        }
        val listening = InstanceChannel.listen(folder) { onShow() }
        return AutoCloseable {
            listening.close()
            held.close()
        }
    }
}
