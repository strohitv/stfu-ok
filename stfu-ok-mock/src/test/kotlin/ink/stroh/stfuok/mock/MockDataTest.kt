package ink.stroh.stfuok.mock

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Path
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/** CS7a1 test 8 (P9, DEC Q391): the mock keeps its own data, beside the real app's, so a real setup is never touched. */
class MockDataTest {
    private val env = mapOf("APPDATA" to "C:\\Users\\u\\AppData\\Roaming")

    private fun prepared(os: String, home: String, vararg args: String): List<String?> {
        val properties = Properties()
        MockData.prepare(arrayOf(*args), properties, env, os, home)
        return listOf(properties.getProperty("stfuok.database.file"), properties.getProperty("logging.file.path"))
    }

    private fun expected(os: String, home: String): List<String> {
        val folder = ApplicationDataDirectory.of(os, home, env).resolve("stfu-ok-mock")
        return listOf(folder.resolve("stfu-ok-mock.db").toString(), folder.resolve("logs").toString())
    }

    @Test
    fun theDatabaseIsStfuMockDbInItsOwnFolderBesideTheRealOneWithItsLog() {
        listOf("Windows 11" to "C:\\Users\\u", "Mac OS X" to "/Users/u", "Linux" to "/home/u").forEach { (os, home) ->
            assertEquals(expected(os, home), prepared(os, home), os)
        }
    }

    @Test
    fun aGivenDatabaseFileWinsAndTheLogGoesBesideIt() {
        val given = Path.of("/tmp/probe/eigene.db")

        assertEquals(listOf(null, given.parent.resolve("logs").toString()), prepared("Linux", "/home/u", "--stfuok.database.file=$given"))
    }
}
