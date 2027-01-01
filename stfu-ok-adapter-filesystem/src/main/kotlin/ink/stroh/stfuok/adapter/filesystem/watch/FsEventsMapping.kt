package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.core.domain.FileChange

/**
 * Turns one FSEvents event of a watched directory into a signal of the port (DEC F1). FSEvents reports real paths
 * ([realRoot], for example /private/var/...), the listener gets them below [root] as the core gave it. Flags of
 * several changes within the latency are merged, so whether the path [exists] now decides between created and
 * deleted; a rename sends both names with the same flag.
 */
internal class FsEventsMapping(
    private val realRoot: String,
    private val root: String,
    private val recursive: Boolean,
    private val exists: (String) -> Boolean,
) {
    sealed interface Signal {
        data class Changed(val change: FileChange) : Signal
        data object Overflow : Signal
        data class Unavailable(val reason: String) : Signal
    }

    fun map(eventPath: String, flags: Int): Signal? {
        val path = eventPath.trimEnd('/')
        return when {
            flags and LOST != 0 -> Signal.Overflow
            flags and ROOT_CHANGED != 0 -> Signal.Unavailable("$root was moved or deleted")
            flags and UNMOUNT != 0 -> if (path == realRoot || realRoot.startsWith("$path/")) Signal.Unavailable("the volume of $root was unmounted") else null
            flags and ITEM_CHANGE == 0 -> null
            path == realRoot -> if (!exists(path)) Signal.Unavailable("$root is gone") else null
            !path.startsWith("$realRoot/") -> null
            else -> changed(path, flags)
        }
    }

    private fun changed(path: String, flags: Int): Signal? {
        val relative = path.removePrefix("$realRoot/")
        if (!recursive && '/' in relative) return null
        val reported = "$root${if (root.endsWith('/')) "" else "/"}$relative"
        val change = when {
            !exists(path) -> FileChange.Deleted(reported)
            flags and (ITEM_CREATED or ITEM_RENAMED) != 0 -> FileChange.Created(reported)
            else -> FileChange.Modified(reported)
        }
        return Signal.Changed(change)
    }

    companion object {
        // FSEventStreamEventFlags from CoreServices FSEvents.h
        const val MUST_SCAN_SUB_DIRS = 0x1
        const val USER_DROPPED = 0x2
        const val KERNEL_DROPPED = 0x4
        const val ROOT_CHANGED = 0x20
        const val UNMOUNT = 0x80
        const val ITEM_CREATED = 0x100
        const val ITEM_REMOVED = 0x200
        const val ITEM_INODE_META_MOD = 0x400
        const val ITEM_RENAMED = 0x800
        const val ITEM_MODIFIED = 0x1000
        const val ITEM_FINDER_INFO_MOD = 0x2000
        const val ITEM_CHANGE_OWNER = 0x4000
        const val ITEM_XATTR_MOD = 0x8000

        private const val LOST = MUST_SCAN_SUB_DIRS or USER_DROPPED or KERNEL_DROPPED
        private const val ITEM_CHANGE = ITEM_CREATED or ITEM_REMOVED or ITEM_INODE_META_MOD or ITEM_RENAMED or ITEM_MODIFIED or
            ITEM_FINDER_INFO_MOD or ITEM_CHANGE_OWNER or ITEM_XATTR_MOD
    }
}
