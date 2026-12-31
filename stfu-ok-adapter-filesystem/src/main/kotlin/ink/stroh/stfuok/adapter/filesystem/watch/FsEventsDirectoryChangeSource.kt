package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.adapter.filesystem.watch.FsEventsMapping.Signal
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_BYTE
import java.lang.foreign.ValueLayout.JAVA_DOUBLE
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.foreign.ValueLayout.JAVA_LONG
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicLong

/**
 * Native directory monitoring on macOS through FSEvents, bound with the FFM API (DEC F1; the JDK only polls there).
 * One stream per watch with file events, no defer and watch root, all on one serial dispatch queue; the listener is
 * called only through [executor] and never after cancel (DEC F6). CoreServices is loaded at the first watch, so the
 * class can be created on every OS; where it cannot be loaded, every watch gives Failed.
 */
class FsEventsDirectoryChangeSource(
    private val executor: Executor,
    private val latencySeconds: Double = 0.3,
) : DirectoryChangeSource, AutoCloseable {

    private inner class Stream(val id: Long, val mapping: FsEventsMapping, val listener: DirectoryListener) {
        @Volatile
        var cancelled = false

        @Volatile
        var ended = false
        var ref: MemorySegment = MemorySegment.NULL

        fun received(paths: List<String>, flags: IntArray) {
            if (ended) return
            var overflowed = false
            for (i in paths.indices) {
                when (val signal = mapping.map(paths[i], flags[i]) ?: continue) {
                    is Signal.Changed -> deliver { changed(signal.change) }
                    Signal.Overflow -> if (!overflowed) deliver { overflow() }.also { overflowed = true }
                    is Signal.Unavailable -> {
                        ended = true
                        return deliver { unavailable(signal.reason) }
                    }
                }
            }
        }

        private fun deliver(signal: DirectoryListener.() -> Unit) = executor.execute { if (!cancelled) listener.signal() }

        /** Stops and releases the native stream once; the core cancels also after unavailable. */
        @Synchronized
        fun cancel() {
            cancelled = true
            ended = true
            streams.remove(id)
            Native.sources.remove(id)
            if (ref == MemorySegment.NULL) return
            val native = Native.get()
            native.stop.invoke(ref)
            native.invalidate.invoke(ref)
            native.release.invoke(ref)
            ref = MemorySegment.NULL
        }
    }

    private val streams = ConcurrentHashMap<Long, Stream>()
    private val ids = AtomicLong()

    @Volatile
    private var closed = false

    override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration {
        if (closed) return WatchRegistration.Failed("directory monitoring has been shut down")
        val root = Path.of(directory)
        if (!Files.isDirectory(root)) return WatchRegistration.Failed("not a directory: $directory")
        val native = try {
            Native.get()
        } catch (e: Throwable) {
            return WatchRegistration.Failed("FSEvents is not available: ${e.javaClass.simpleName}: ${e.message}")
        }
        val realRoot = root.toRealPath().toString()
        val stream = Stream(ids.incrementAndGet(), FsEventsMapping(realRoot, directory, recursive) { Files.exists(Path.of(it)) }, listener)
        Native.sources[stream.id] = this
        streams[stream.id] = stream
        val ref = try {
            native.create(realRoot, stream.id, latencySeconds)
        } catch (e: Throwable) {
            stream.cancel()
            return WatchRegistration.Failed("FSEvents cannot watch $directory: ${e.javaClass.simpleName}: ${e.message}")
        }
        stream.ref = ref
        return WatchRegistration.Active { stream.cancel() }
    }

    override fun close() {
        closed = true
        streams.values.toList().forEach { it.cancel() }
    }

    /** Called on the dispatch queue through the one upcall stub; [id] names the stream. */
    internal fun received(id: Long, paths: List<String>, flags: IntArray) {
        streams[id]?.received(paths, flags)
    }

    /** The CoreServices functions, the dispatch queue and the upcall stub; loaded once for the process. */
    private class Native private constructor() {
        private val linker = Linker.nativeLinker()
        private val arena = Arena.global()
        private val coreServices = SymbolLookup.libraryLookup("/System/Library/Frameworks/CoreServices.framework/CoreServices", arena)
        private val coreFoundation = SymbolLookup.libraryLookup("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation", arena)
        private val system = SymbolLookup.libraryLookup("/usr/lib/libSystem.B.dylib", arena)

        private fun function(lookup: SymbolLookup, name: String, descriptor: FunctionDescriptor): MethodHandle =
            linker.downcallHandle(lookup.findOrThrow(name), descriptor)

        private val cfStringCreate = function(coreFoundation, "CFStringCreateWithCString", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, JAVA_INT))
        private val cfArrayCreate = function(coreFoundation, "CFArrayCreate", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS))
        private val cfRelease = function(coreFoundation, "CFRelease", FunctionDescriptor.ofVoid(ADDRESS))
        private val arrayCallBacks = coreFoundation.findOrThrow("kCFTypeArrayCallBacks")
        private val streamCreate = function(
            coreServices, "FSEventStreamCreate",
            FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, JAVA_DOUBLE, JAVA_INT),
        )
        private val setDispatchQueue = function(coreServices, "FSEventStreamSetDispatchQueue", FunctionDescriptor.ofVoid(ADDRESS, ADDRESS))
        private val start = function(coreServices, "FSEventStreamStart", FunctionDescriptor.of(JAVA_BYTE, ADDRESS))
        val stop = function(coreServices, "FSEventStreamStop", FunctionDescriptor.ofVoid(ADDRESS))
        val invalidate = function(coreServices, "FSEventStreamInvalidate", FunctionDescriptor.ofVoid(ADDRESS))
        val release = function(coreServices, "FSEventStreamRelease", FunctionDescriptor.ofVoid(ADDRESS))

        private val queue: MemorySegment = function(system, "dispatch_queue_create", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS))
            .invoke(arena.allocateFrom("ink.stroh.stfuok.fsevents"), MemorySegment.NULL) as MemorySegment

        private val callback: MemorySegment = linker.upcallStub(
            MethodHandles.lookup().findStatic(
                Native::class.java, "callback",
                MethodType.methodType(
                    Void.TYPE, MemorySegment::class.java, MemorySegment::class.java, Long::class.javaPrimitiveType,
                    MemorySegment::class.java, MemorySegment::class.java, MemorySegment::class.java,
                ),
            ),
            FunctionDescriptor.ofVoid(ADDRESS, ADDRESS, JAVA_LONG, ADDRESS, ADDRESS, ADDRESS),
            arena,
        )

        /** A started stream on [path]; its context carries [id]. */
        fun create(path: String, id: Long, latency: Double): MemorySegment = Arena.ofConfined().use { local ->
            val cfPath = cfStringCreate.invoke(MemorySegment.NULL, local.allocateFrom(path), UTF8) as MemorySegment
            check(cfPath != MemorySegment.NULL) { "CFStringCreateWithCString failed" }
            val values = local.allocate(ADDRESS).also { it.set(ADDRESS, 0, cfPath) }
            val paths = cfArrayCreate.invoke(MemorySegment.NULL, values, 1L, arrayCallBacks) as MemorySegment
            cfRelease.invoke(cfPath)
            check(paths != MemorySegment.NULL) { "CFArrayCreate failed" }
            // FSEventStreamContext {version, info, retain, release, copyDescription}; FSEvents copies it.
            val context = local.allocate(ADDRESS.byteSize() * 5)
            context.set(ADDRESS, ADDRESS.byteSize(), MemorySegment.ofAddress(id))
            val stream = streamCreate.invoke(MemorySegment.NULL, callback, context, paths, SINCE_NOW, latency, CREATE_FLAGS) as MemorySegment
            cfRelease.invoke(paths)
            check(stream != MemorySegment.NULL) { "FSEventStreamCreate failed" }
            setDispatchQueue.invoke(stream, queue)
            if ((start.invoke(stream) as Byte).toInt() == 0) {
                invalidate.invoke(stream)
                release.invoke(stream)
                error("FSEventStreamStart failed")
            }
            stream
        }

        companion object {
            private const val UTF8 = 0x08000100
            private const val SINCE_NOW = -1L
            private const val NO_DEFER = 0x2
            private const val WATCH_ROOT = 0x4
            private const val FILE_EVENTS = 0x10
            private const val CREATE_FLAGS = NO_DEFER or WATCH_ROOT or FILE_EVENTS

            /** The source of each stream id, for the one upcall stub. */
            val sources = ConcurrentHashMap<Long, FsEventsDirectoryChangeSource>()

            private val instance by lazy { Native() }

            fun get(): Native = instance

            /** FSEventStreamCallback; an exception here would end the JVM, so none leaves it. */
            @JvmStatic
            fun callback(stream: MemorySegment, info: MemorySegment, count: Long, eventPaths: MemorySegment, eventFlags: MemorySegment, ids: MemorySegment) {
                try {
                    val id = info.address()
                    val source = sources[id] ?: return
                    val n = count.toInt()
                    val pathArray = eventPaths.reinterpret(ADDRESS.byteSize() * n)
                    val paths = List(n) { pathArray.getAtIndex(ADDRESS, it.toLong()).reinterpret(Long.MAX_VALUE).getString(0) }
                    val flagArray = eventFlags.reinterpret(JAVA_INT.byteSize() * n)
                    val flags = IntArray(n) { flagArray.getAtIndex(JAVA_INT, it.toLong()) }
                    source.received(id, paths, flags)
                } catch (e: Throwable) {
                    System.getLogger(FsEventsDirectoryChangeSource::class.java.name)
                        .log(System.Logger.Level.WARNING, "FSEvents callback failed: {0}", e.toString())
                }
            }
        }
    }
}
