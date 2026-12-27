package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.JAVA_INT
import java.nio.charset.StandardCharsets

/**
 * Finds a shown window of this process by its title (AC2b P2): the visible top-level windows with that title, the
 * first that belongs to this process. Public Win32 calls only, so it works for a Swing frame and a JavaFX Stage alike.
 */
internal object NativeWindowFinder {
    /** The window handle, or null when this process shows no window titled [title]. */
    fun find(title: String): Long? = Arena.ofConfined().use { arena ->
        val text = arena.allocateFrom(title, StandardCharsets.UTF_16LE)
        val own = Win32.getCurrentProcessId.invokeWithArguments() as Int
        val process = arena.allocate(JAVA_INT)
        val titled = { after: MemorySegment ->
            (Win32.findWindowEx.invokeWithArguments(MemorySegment.NULL, after, MemorySegment.NULL, text) as MemorySegment).takeIf { it.address() != 0L }
        }
        generateSequence(titled(MemorySegment.NULL), titled).firstOrNull { window ->
            Win32.getWindowThreadProcessId.invokeWithArguments(window, process)
            process.get(JAVA_INT, 0) == own && Win32.isWindowVisible.invokeWithArguments(window) as Int != 0
        }?.address()
    }
}
