package ink.stroh.stfuok.adapter.updater

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The macOS helper script really run (DEC Q128, Q130, J6, J7) on a fake bundle in a temporary folder: with the real
 * ditto on macOS, elsewhere (Linux) with a stand-in that unpacks through unzip; "open" is a stand-in that records
 * what it started. Not part of the Windows build (no /bin/sh there).
 */
class MacHelperScriptIT {
    @TempDir
    lateinit var temp: Path

    private val mac = System.getProperty("os.name").lowercase().startsWith("mac")
    private val apps by lazy { Files.createDirectories(temp.resolve("Applications")) }
    private val bundle by lazy { apps.resolve("stfu-ok.app") }
    private val log by lazy { temp.resolve("logs").resolve("updater.log") }
    private val opened by lazy { temp.resolve("opened.txt") }
    private val programs = mutableListOf<Process>()

    @AfterEach
    fun end() {
        programs.forEach { it.destroyForcibly() }
        apps.toFile().setWritable(true)
    }

    private fun executable(name: String, text: String): String {
        val file = Files.writeString(temp.resolve(name), "#!/bin/sh\n$text\n")
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rwx------"))
        return file.toString()
    }

    private val ditto by lazy { if (mac) "/usr/bin/ditto" else executable("ditto", "unzip -q \"\$3\" -d \"\$4\"") }
    private val failingDitto by lazy { executable("failing-ditto", "exit 1") }
    private val xattr by lazy { if (mac) "/usr/bin/xattr" else executable("xattr", "exit 0") }
    private val open by lazy { executable("open", "echo \"\$2\" >> \"${opened}\"; cat \"\$2/Contents/version.txt\" >> \"${opened}\"") }

    private fun oldBundle() {
        Files.createDirectories(bundle.resolve("Contents"))
        Files.writeString(bundle.resolve("Contents/version.txt"), "1.1.0")
    }

    private fun zip(version: String): Path {
        val zip = temp.resolve("stfu-ok-$version-macos-aarch64.zip")
        ZipOutputStream(Files.newOutputStream(zip)).use { out ->
            out.putNextEntry(ZipEntry("stfu-ok.app/Contents/version.txt"))
            out.write(version.toByteArray())
            out.closeEntry()
        }
        return zip
    }

    /** A program that runs until the test ends it, standing in for the app. */
    private fun app(): Process = ProcessBuilder("/bin/sh", "-c", "read line").start().also { programs += it }

    private fun helper(pid: Long, zip: Path, ditto: String = this.ditto): Process {
        val script = Files.createDirectories(temp.resolve("updates")).resolve("update-macos.sh")
        HelperUpdateInstaller::class.java.getResourceAsStream("update-macos.sh")!!.use { Files.copy(it, script) }
        return ProcessBuilder("/bin/sh", script.toString(), pid.toString(), zip.toString(), bundle.toString(), log.toString(), ditto, xattr, open)
            .redirectErrorStream(true).start().also { programs += it }
    }

    private fun Process.ended(): Int {
        assertTrue(waitFor(30, TimeUnit.SECONDS), "the helper did not end")
        return exitValue()
    }

    @Test
    fun theHelperWaitsForTheAppThenReplacesTheBundleAndStartsIt() {
        oldBundle()
        val app = app()
        val zip = zip("1.2.0")
        val helper = helper(app.pid(), zip)

        val waited = !helper.waitFor(2, TimeUnit.SECONDS)
        app.outputStream.close()

        assertEquals(0, helper.ended())
        assertTrue(waited, "the helper did not wait for the app")
        assertEquals("1.2.0", bundle.resolve("Contents/version.txt").readText())
        assertEquals(listOf(bundle.toString(), "1.2.0"), Files.readAllLines(opened))
        assertFalse(apps.resolve("stfu-ok.app.old").exists(), "the backup is still there")
        assertFalse(zip.exists(), "the update is still there")
        assertTrue(log.readText().lines().last { it.isNotBlank() } == "updated", log.readText())
    }

    @Test
    fun aFailedUnpackRestoresTheOldBundleAndStartsIt() {
        oldBundle()

        val code = helper(ended(), zip("1.2.0"), failingDitto).ended()

        assertEquals(1, code)
        assertEquals("1.1.0", bundle.resolve("Contents/version.txt").readText())
        assertEquals(listOf(bundle.toString(), "1.1.0"), Files.readAllLines(opened))
        assertTrue("install failed: unpacking failed; the old version stays" in log.readText(), log.readText())
    }

    @Test
    fun anArchiveWithoutTheBundleRestoresTheOldOne() {
        oldBundle()
        val empty = temp.resolve("empty.zip")
        ZipOutputStream(Files.newOutputStream(empty)).use { out -> out.putNextEntry(ZipEntry("other/readme.txt")); out.closeEntry() }

        assertEquals(1, helper(ended(), empty).ended())
        assertEquals("1.1.0", bundle.resolve("Contents/version.txt").readText())
        assertTrue("the archive holds no stfu-ok.app" in log.readText(), log.readText())
    }

    /** DEC Q128: a folder the user cannot write to keeps the old version and says to update by hand. */
    @Test
    fun aBundleThatCannotBeReplacedStaysAndTheLogSaysToUpdateByHand() {
        oldBundle()
        apps.toFile().setWritable(false)

        assertEquals(1, helper(ended(), zip("1.2.0")).ended())
        assertEquals("1.1.0", bundle.resolve("Contents/version.txt").readText())
        assertTrue("update by hand" in log.readText(), log.readText())
        assertEquals(listOf(bundle.toString(), "1.1.0"), Files.readAllLines(opened))
    }

    /** The process id of a program that has ended already. */
    private fun ended(): Long = ProcessBuilder("/bin/sh", "-c", "exit 0").start().also { it.waitFor(30, TimeUnit.SECONDS) }.pid()
}
