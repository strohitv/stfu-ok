package ink.stroh.stfuok.startup

import java.nio.file.Path
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q229: the lock lives beside the database file: --stfuok.database.file, the system property, the variable, or the default. */
class InstanceFolderTest {
    @Test
    fun theFolderFollowsTheDatabaseFile() {
        val none = Properties()
        val property = Properties().apply { setProperty("stfuok.database.file", "/p/stfu-ok.db") }
        val env = mapOf("STFUOK_DATABASE_FILE" to "/e/stfu-ok.db", "XDG_DATA_HOME" to "/x")

        assertEquals(
            listOf("/a", "/p", "/e", "/x/stfu-ok").map { Path.of(it).toAbsolutePath() },
            listOf(
                InstanceFolder.of(arrayOf("--stfuok.database.file=/a/stfu-ok.db"), property, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), property, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), none, env, "Linux", "/home/u"),
                InstanceFolder.of(arrayOf(), none, mapOf("XDG_DATA_HOME" to "/x"), "Linux", "/home/u"),
            ),
        )
    }
}
