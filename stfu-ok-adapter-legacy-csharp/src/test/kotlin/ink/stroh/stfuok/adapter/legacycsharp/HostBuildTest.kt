package ink.stroh.stfuok.adapter.legacycsharp

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.assertEquals

/** CS5 P2, DEC Q372 (a): the host is compiled on the user's machine, once per version of its source. */
@Timeout(10)
class HostBuildTest {

    @TempDir
    lateinit var folder: Path

    private val compiled = AtomicInteger()

    /** A compiler that writes the source's text as the "exe". */
    private val compiler: (Path, Path) -> Unit = { source, out ->
        compiled.incrementAndGet()
        Files.writeString(out, "exe of " + Files.readString(source))
    }

    @Test
    fun theFirstCallCompilesAndLaterCallsReuseTheExeUntilTheSourceChanges() {
        val first = HostBuild(folder, "class A { }", compiler).hostExe()
        val again = HostBuild(folder, "class A { }", compiler).hostExe()
        val count = compiled.get()
        val changed = HostBuild(folder, "class B { }", compiler).hostExe()

        assertEquals(folder.resolve(HostBuild.HOST_NAME), first)
        assertEquals(listOf(first, 1), listOf(again, count))
        assertEquals(listOf("exe of class B { }", "2"), listOf(Files.readString(changed), "${compiled.get()}"))
    }

    @Test
    fun aFailedCompileIsAnErrorWithTheMessagesAndLeavesNoExe() {
        val failing: (Path, Path) -> Unit = { _, out ->
            Files.writeString(out, "half")
            throw IllegalStateException("error CS1002: ; expected")
        }

        val error = runCatching { HostBuild(folder, "class A {", failing).hostExe() }.exceptionOrNull()

        assertEquals("error CS1002: ; expected", error?.message)
        assertEquals(emptyList(), Files.list(folder).use { files -> files.map { "${it.fileName}" }.filter { it.endsWith(".exe") || it.endsWith(".new") }.toList() })
    }

    @Test
    fun twoCallsAtOnceCompileOnce() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val slow: (Path, Path) -> Unit = { source, out ->
            started.countDown()
            release.await()
            compiler(source, out)
        }
        val build = HostBuild(folder, "class A { }", slow)

        val first = thread { runCatching { build.hostExe() } }
        check(started.await(5, TimeUnit.SECONDS)) { "the first build did not start" }
        val second = thread { runCatching { build.hostExe() } }
        release.countDown()
        first.join()
        second.join()

        assertEquals(1, compiled.get())
    }
}
