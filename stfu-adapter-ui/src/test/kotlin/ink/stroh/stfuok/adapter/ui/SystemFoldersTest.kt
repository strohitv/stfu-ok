package ink.stroh.stfuok.adapter.ui

import java.nio.file.Path
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** U47, DEC Q227: the logs folder in the system's file manager; a failure calls back. */
class SystemFoldersTest {
    @Test
    fun theFolderIsOpenedOrTheFailureReported() {
        val opened = mutableListOf<String>()
        var failures = 0
        val now = Executor { it.run() }

        SystemFolders(open = { opened += it.toString() }, worker = now).open(Path.of("/data/logs")) { failures++ }
        SystemFolders(open = { error("no desktop") }, worker = now).open(Path.of("/data/logs")) { failures++ }

        assertEquals(listOf("/data/logs"), opened)
        assertEquals(1, failures)
    }
}
