package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.invoke.MethodHandle

/**
 * The few Win32 and COM functions of the Windows taskbar progress (AC2b P1), through the FFM API. Each library and
 * function is linked at its first use, so other systems never load them; there the first use throws, which the
 * callers guard (DEC G6).
 */
internal object Win32 {
    private val user32 by lazy { library("user32") }
    private val kernel32 by lazy { library("kernel32") }
    private val ole32 by lazy { library("ole32") }

    val findWindowEx by lazy { function(user32, "FindWindowExW", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, ADDRESS, ADDRESS)) }
    val getWindowThreadProcessId by lazy { function(user32, "GetWindowThreadProcessId", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS)) }
    val isWindowVisible by lazy { function(user32, "IsWindowVisible", FunctionDescriptor.of(JAVA_INT, ADDRESS)) }
    val getCurrentProcessId by lazy { function(kernel32, "GetCurrentProcessId", FunctionDescriptor.of(JAVA_INT)) }
    val coInitializeEx by lazy { function(ole32, "CoInitializeEx", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT)) }
    val coCreateInstance by lazy { function(ole32, "CoCreateInstance", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS)) }
    val coUninitialize by lazy { function(ole32, "CoUninitialize", FunctionDescriptor.ofVoid()) }

    /** The method at [index] of the COM object [instance]'s table of methods. */
    fun method(instance: MemorySegment, index: Int, descriptor: FunctionDescriptor): MethodHandle {
        val table = instance.reinterpret(ADDRESS.byteSize()).get(ADDRESS, 0).reinterpret(ADDRESS.byteSize() * (index + 1))
        return Linker.nativeLinker().downcallHandle(table.getAtIndex(ADDRESS, index.toLong()), descriptor)
    }

    /** A failed HRESULT (negative) becomes an exception that names [what]. */
    fun check(result: Int, what: String) {
        if (result < 0) throw IllegalStateException("$what failed: 0x%08X".format(result))
    }

    private fun library(name: String) = SymbolLookup.libraryLookup(name, Arena.global())

    private fun function(library: SymbolLookup, name: String, descriptor: FunctionDescriptor): MethodHandle =
        Linker.nativeLinker().downcallHandle(library.find(name).orElseThrow { IllegalStateException("$name not found") }, descriptor)
}
