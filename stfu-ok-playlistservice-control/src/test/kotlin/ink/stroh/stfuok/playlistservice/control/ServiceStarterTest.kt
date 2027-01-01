package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q315 (a): the service on this computer as its own process. */
class ServiceStarterTest {
    private val launched = mutableListOf<List<String>>()

    /** PS11 test 6 (DEC Q375 b): a client file given to the control program goes on to the service; else none. */
    @Test
    fun theClientFileOfTheControlProgramGoesOnToTheService() {
        val jar = Path.of("/opt/stfu/stfu-ok-playlistservice.jar")
        val java = Path.of("/jdk/bin/java")

        ServiceStarter(java, { jar }, clientFile = Path.of("/home/u/client_secret.json")) { launched += it }.start(Path.of("/data/ps"))
        ServiceStarter(java, { jar }) { launched += it }.start(Path.of("/data/ps"))

        val base = listOf("/jdk/bin/java", "-jar", "/opt/stfu/stfu-ok-playlistservice.jar", "--stfuok.playlistservice.folder=/data/ps")
        assertEquals(
            listOf(base + "--stfuok.playlistservice.google.client-file=/home/u/client_secret.json", base),
            launched.map { command -> command.map { it.replace('\\', '/') } },
        )
    }
}
