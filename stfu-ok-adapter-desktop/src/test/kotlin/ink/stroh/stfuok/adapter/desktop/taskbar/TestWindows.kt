package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_INT
import java.nio.charset.StandardCharsets

/** Plain native windows for the Windows tests (AC2b P6): no AWT, no JavaFX. Opened and destroyed on the test thread. */
internal object TestWindows {
    private val user32 by lazy { SymbolLookup.libraryLookup("user32", Arena.global()) }
    private val createWindow by lazy {
        Linker.nativeLinker().downcallHandle(
            user32.find("CreateWindowExW").orElseThrow(),
            FunctionDescriptor.of(ADDRESS, JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS),
        )
    }
    private val destroyWindow by lazy { Linker.nativeLinker().downcallHandle(user32.find("DestroyWindow").orElseThrow(), FunctionDescriptor.of(JAVA_INT, ADDRESS)) }

    private const val WS_OVERLAPPEDWINDOW = 0x00CF0000
    private const val WS_VISIBLE = 0x10000000

    /** A top-level window titled [title], shown with a taskbar button when [visible]. */
    fun open(title: String, visible: Boolean): MemorySegment = Arena.ofConfined().use { arena ->
        val style = WS_OVERLAPPEDWINDOW or (if (visible) WS_VISIBLE else 0)
        val window = createWindow.invokeWithArguments(
            0, arena.allocateFrom("STATIC", StandardCharsets.UTF_16LE), arena.allocateFrom(title, StandardCharsets.UTF_16LE), style,
            100, 100, 320, 200, MemorySegment.NULL, MemorySegment.NULL, MemorySegment.NULL, MemorySegment.NULL,
        ) as MemorySegment
        check(window.address() != 0L) { "CreateWindowExW failed" }
        window
    }

    fun destroy(window: MemorySegment) {
        destroyWindow.invokeWithArguments(window)
    }
}
