package ink.stroh.stfuok.adapter.legacycsharp

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals

/** CS4 P5: the packages for the host's tests are pinned; a package with another hash fails before anything runs. */
class HostFixtureTest {

    @TempDir
    lateinit var cache: Path

    @Test
    fun aPackageWithAnotherHashFailsBeforeAnythingRuns() {
        val changed = Files.writeString(cache.resolve("system.reflection.metadata.1.4.1.nupkg"), "not the package")

        val error = runCatching { HostFixture.nugetPackage(HostFixture.PACKAGES.last(), cache) }.exceptionOrNull()

        assertEquals("system.reflection.metadata.1.4.1.nupkg has another SHA-256 than the pinned one", error?.message)
        assertEquals("not the package", Files.readString(changed))
    }
}
