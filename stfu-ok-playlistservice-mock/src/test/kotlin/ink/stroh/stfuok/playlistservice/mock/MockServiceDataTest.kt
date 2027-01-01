package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

/** CS7a3 test 3 (P4, P5): the mock service keeps its own folder and starts without Google client data. */
class MockServiceDataTest {
    private val env = mapOf("APPDATA" to "C:\\Users\\u\\AppData\\Roaming")

    private fun prepared(args: Array<String>, os: String, home: String, env: Map<String, String> = this.env): Properties =
        Properties().also { MockServiceData.prepare(args, it, env, os, home) }

    @Test
    fun theDefaultFolderIsItsOwnBesideTheRealService() {
        listOf("Windows 11" to "C:\\Users\\u", "Mac OS X" to "/Users/u", "Linux" to "/home/u").forEach { (os, home) ->
            val expected = ApplicationDataDirectory.of(os, home, env).resolve("stfu-ok-playlistservice-mock").toString()

            assertEquals(expected, prepared(emptyArray(), os, home).getProperty("stfuok.playlistservice.folder"), os)
        }
    }

    @Test
    fun aGivenFolderWins() {
        assertEquals(null, prepared(arrayOf("--stfuok.playlistservice.folder=/tmp/eigen"), "Linux", "/home/u").getProperty("stfuok.playlistservice.folder"))
        assertEquals(null, prepared(emptyArray(), "Linux", "/home/u", env + ("STFUOK_PLAYLISTSERVICE_FOLDER" to "/tmp/eigen")).getProperty("stfuok.playlistservice.folder"))
    }

    @Test
    fun madeUpClientDataOnlyWhereNoneAreGiven() {
        val none = prepared(emptyArray(), "Linux", "/home/u")
        val given = prepared(emptyArray(), "Linux", "/home/u", env + ("STFUOK_GOOGLE_CLIENT_ID" to "real") + ("STFUOK_GOOGLE_CLIENT_SECRET" to "real"))
        val file = prepared(arrayOf("--stfuok.playlistservice.google.client-file=/tmp/client.json"), "Linux", "/home/u")

        assertEquals(listOf("stfu-ok-mock-client", "stfu-ok-mock-secret"), listOf(none.getProperty("STFUOK_GOOGLE_CLIENT_ID"), none.getProperty("STFUOK_GOOGLE_CLIENT_SECRET")))
        assertEquals(listOf(null, null), listOf(given.getProperty("STFUOK_GOOGLE_CLIENT_ID"), given.getProperty("STFUOK_GOOGLE_CLIENT_SECRET")))
        assertEquals(null, file.getProperty("STFUOK_GOOGLE_CLIENT_ID"))
    }
}
