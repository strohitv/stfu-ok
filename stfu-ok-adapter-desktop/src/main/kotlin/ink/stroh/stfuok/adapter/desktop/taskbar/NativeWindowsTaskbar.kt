package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.foreign.ValueLayout.JAVA_LONG
import java.lang.invoke.MethodHandle

/**
 * The Windows taskbar interface (ITaskbarList3) through the FFM API (AC2b P1, P3): a window is its handle. All calls
 * come from one thread: the first one starts COM there (single-threaded apartment) and creates the taskbar object,
 * [close] releases it and ends COM again. A failed call throws, which WindowsTaskbarProgress guards (DEC G6).
 */
internal class NativeWindowsTaskbar : WindowTaskbar<Long>, AutoCloseable {
    private var comStarted = false
    private var taskbar: Taskbar? = null

    private class Taskbar(val instance: MemorySegment, val value: MethodHandle, val state: MethodHandle, val release: MethodHandle)

    override fun setValue(window: Long, percent: Int) {
        val taskbar = taskbar()
        Win32.check(taskbar.value.invokeWithArguments(taskbar.instance, MemorySegment.ofAddress(window), percent.toLong(), 100L) as Int, "SetProgressValue")
    }

    override fun setState(window: Long, state: WindowsProgressState) {
        val taskbar = taskbar()
        Win32.check(taskbar.state.invokeWithArguments(taskbar.instance, MemorySegment.ofAddress(window), state.flag) as Int, "SetProgressState")
    }

    override fun close() {
        try {
            taskbar?.let { it.release.invokeWithArguments(it.instance) }
        } finally {
            taskbar = null
            if (comStarted) {
                comStarted = false
                Win32.coUninitialize.invokeWithArguments()
            }
        }
    }

    private fun taskbar(): Taskbar = taskbar ?: create().also { taskbar = it }

    private fun create(): Taskbar = Arena.ofConfined().use { arena ->
        if (!comStarted) {
            val started = Win32.coInitializeEx.invokeWithArguments(MemorySegment.NULL, COINIT_APARTMENTTHREADED) as Int
            // RPC_E_CHANGED_MODE: COM already runs on this thread in another mode; usable, but not ours to end.
            if (started != RPC_E_CHANGED_MODE) Win32.check(started, "CoInitializeEx")
            comStarted = started >= 0
        }
        val out = arena.allocate(ADDRESS)
        val created = Win32.coCreateInstance.invokeWithArguments(
            comGuid(arena, CLSID_TASKBAR_LIST), MemorySegment.NULL, CLSCTX_INPROC_SERVER, comGuid(arena, IID_TASKBAR_LIST3), out,
        ) as Int
        Win32.check(created, "CoCreateInstance(TaskbarList)")
        val instance = out.get(ADDRESS, 0)
        val release = Win32.method(instance, RELEASE, FunctionDescriptor.of(JAVA_INT, ADDRESS))
        val init = Win32.method(instance, HR_INIT, FunctionDescriptor.of(JAVA_INT, ADDRESS)).invokeWithArguments(instance) as Int
        if (init < 0) {
            release.invokeWithArguments(instance)
            Win32.check(init, "HrInit")
        }
        Taskbar(
            instance,
            Win32.method(instance, SET_PROGRESS_VALUE, FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_LONG, JAVA_LONG)),
            Win32.method(instance, SET_PROGRESS_STATE, FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT)),
            release,
        )
    }

    private companion object {
        const val CLSID_TASKBAR_LIST = "56FDF344-FD6D-11d0-958A-006097C9A090"
        const val IID_TASKBAR_LIST3 = "EA1AFB91-9E28-4B86-90E9-9E9F8A5EEFAF"
        const val COINIT_APARTMENTTHREADED = 0x2
        const val CLSCTX_INPROC_SERVER = 0x1
        const val RPC_E_CHANGED_MODE = 0x80010106.toInt()

        // The methods' places: IUnknown (0-2), ITaskbarList (3-7), ITaskbarList2 (8), ITaskbarList3 (9-).
        const val RELEASE = 2
        const val HR_INIT = 3
        const val SET_PROGRESS_VALUE = 9
        const val SET_PROGRESS_STATE = 10
    }
}
