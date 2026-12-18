package ink.stroh.stfuok.startup

import java.nio.file.Path
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229: the lock lives beside the database file: --stfu.database.file, the system property, the variable, or the default. */
class InstanceFolderTest {
    @Test
    fun theFolderFollowsTheDatabaseFile() {
        val none = Properties()
        val property = Properties().apply { setProperty("stfu.database.file", "/p/stfu.db") }
        val env = mapOf("STFU_DATABASE_FILE" to "/e/stfu.db", "XDG_DATA_HOME" to "/x")

        assertEquals(
            listOf("/a", "/p", "/e", "/x/stfu-ok").map { Path.of(it).toAbsolutePath() },
            listOf(
                InstanceFolder.of(arrayOf("--stfu.database.file=/a/stfu.db"), property, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), property, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), none, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), none, mapOf("XDG_DATA_HOME" to "/x"), "Linux", "/home/u"),
            ),
        )
    }
}
