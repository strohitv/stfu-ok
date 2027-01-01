package ink.stroh.stfuok.playlistservice.setup

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS10 items 2-5: the ready files of packaging/playlistservice/ for the server guide (docs/server-guide.md). */
class ReadyFilesTest {
    private val ready: Path = Path.of("..", "packaging", "playlistservice")

    private fun text(file: String): String = Files.readString(ready.resolve(file))

    /** PS10 item 2: the files of the setup's managers are its definitions; every other one starts the same command. */
    @Test
    fun everyReadyFileStartsTheServiceWithTheArgumentsOfTheSetupsDefinitions() {
        assertEquals(Definitions.systemdSystem(SERVER, ACCOUNT), text("systemd/system/stfu-ok-playlistservice.service"))
        // systemd's %h (the user's home) stays a specifier here; the setup writes the real folder, so it escapes %.
        assertEquals(Definitions.systemdUser(LINUX_USER).replace("%%h", "%h"), text("systemd/user/stfu-ok-playlistservice.service"))
        assertEquals(Definitions.launchAgent(MAC), text("launchd/agent/ink.stroh.stfu-ok-playlistservice.plist"))
        assertEquals(Definitions.launchDaemon(MAC, "YOUR-NAME"), text("launchd/daemon/ink.stroh.stfu-ok-playlistservice.plist"))
        // Task Scheduler imports UTF-16 with a byte order mark, as its own export writes it.
        val task = Files.readAllBytes(ready.resolve("windows/stfu-ok-playlistservice-task.xml"))
        assertEquals(listOf(0xFF.toByte(), 0xFE.toByte()), task.take(2))
        assertEquals(Definitions.windowsBootTask(WINDOWS, "YOUR-COMPUTER\\YOUR-NAME"), String(task, Charsets.UTF_16))
        for (file in OTHER_INIT_FILES) {
            val content = text(file)
            var from = content.indexOf(SERVER.java.substringAfterLast('/')).also { assertTrue(it >= 0, "$file starts no java") }
            for (argument in SERVER.arguments.drop(1)) {
                from = content.indexOf(argument, from).also { assertTrue(it >= 0, "$file lacks $argument after the java") }
            }
        }
    }

    /**
     * PS10 item 3 (DEC Q311 b): a system service runs as the account stfu-ok-playlistservice (macOS and Windows as
     * the user who installs it) and starts again after a failure. runit and s6 always start a run script again;
     * SysV init cannot (the guide says so).
     */
    @Test
    fun eachInitFileNamesTheAccountAndRestartsAfterAFailure() {
        val expected = mapOf(
            "systemd/system/stfu-ok-playlistservice.service" to listOf("User=$ACCOUNT", "Restart=on-failure"),
            "systemd/user/stfu-ok-playlistservice.service" to listOf("Restart=on-failure"),
            "openrc/stfu-ok-playlistservice" to listOf("command_user=\"$ACCOUNT\"", "supervisor=supervise-daemon"),
            "runit/run" to listOf("exec chpst -u $ACCOUNT "),
            "s6/run" to listOf("s6-setuidgid $ACCOUNT"),
            "dinit/stfu-ok-playlistservice" to listOf("run-as = $ACCOUNT", "restart = true"),
            "sysv/stfu-ok-playlistservice" to listOf("--chuid $ACCOUNT", "does not start a service again after a failure"),
            "freebsd/stfu_ok_playlistservice" to listOf("-u $ACCOUNT -r "),
            "launchd/agent/ink.stroh.stfu-ok-playlistservice.plist" to listOf("<key>KeepAlive</key>"),
            "launchd/daemon/ink.stroh.stfu-ok-playlistservice.plist" to listOf("<key>UserName</key>", "<key>KeepAlive</key>"),
        )
        for ((file, marks) in expected) for (mark in marks) assertTrue(mark in text(file), "$file lacks $mark")
        val task = String(Files.readAllBytes(ready.resolve("windows/stfu-ok-playlistservice-task.xml")), Charsets.UTF_16)
        assertTrue("<RestartOnFailure>" in task && "<LogonType>S4U</LogonType>" in task, task)
    }

    /** PS10 item 4 (DEC Q305 a): the image and the compose file everyone builds from the release JAR. */
    @Test
    fun theContainerRunsJava25AsANonRootAccountWithTheFolderAsVolume() {
        val docker = text("docker/Dockerfile")
        val entry = "ENTRYPOINT [\"java\", \"-jar\", \"/opt/stfu-ok-playlistservice/stfu-ok-playlistservice.jar\", " +
            "\"--stfuok.playlistservice.folder=/data\", \"${ServiceCommand.MANAGED}\", " +
            "\"--stfuok.playlistservice.server.reachable-from-other-computers=true\"]"
        for (mark in listOf("FROM eclipse-temurin:25-jre", "VOLUME /data", "EXPOSE 45892", "USER $ACCOUNT", entry)) {
            assertTrue(docker.lines().any { it.trim() == mark }, "the Dockerfile lacks: $mark")
        }
        val compose = text("docker/compose.yaml")
        for (mark in listOf("\"45892:45892\"", "stfu-ok-playlistservice:/data", "restart: unless-stopped")) {
            assertTrue(mark in compose, "the compose file lacks $mark")
        }
    }

    /** PS10 item 5 (DEC Q307): the proxies forward to the service on this machine and keep the access key's header. */
    @Test
    fun theProxyExamplesForwardToTheLocalServiceWithTheAuthorizationHeader() {
        val nginx = text("proxy/nginx.conf")
        assertTrue("proxy_pass https://127.0.0.1:45892;" in nginx, nginx)
        assertTrue("proxy_set_header Authorization \$http_authorization;" in nginx, nginx)
        val caddy = text("proxy/Caddyfile")
        assertTrue("reverse_proxy https://127.0.0.1:45892" in caddy, caddy)
        assertTrue("header_up Authorization {http.request.header.Authorization}" in caddy, caddy)
    }

    /** PS10 item 6 (DEC Q332 a): the server guide links every ready file, and every link names one. */
    @Test
    fun theServerGuideLinksEveryReadyFile() {
        val guide = Files.readString(Path.of("..", "docs", "server-guide.md"))
        val linked = Regex("""\]\(\.\./packaging/playlistservice/([^)]+)\)""").findAll(guide).map { it.groupValues[1] }.toSortedSet()
        val files = Files.walk(ready).use { paths ->
            paths.filter(Files::isRegularFile).map { ready.relativize(it).joinToString("/") }.toList()
        }.toSortedSet()

        assertEquals(files, linked)
    }

    companion object {
        const val ACCOUNT = "stfu-ok-playlistservice"
        val SERVER = ServiceCommand(
            "/usr/bin/java", "/opt/stfu-ok-playlistservice/stfu-ok-playlistservice.jar", "/var/lib/stfu-ok-playlistservice",
        )
        val LINUX_USER = SERVER.copy(folder = "%h/.local/share/stfu-ok-playlistservice")
        val MAC = ServiceCommand(
            "/usr/bin/java", "/usr/local/stfu-ok-playlistservice/stfu-ok-playlistservice.jar",
            "/Users/YOUR-NAME/Library/Application Support/stfu-ok-playlistservice",
        )
        val WINDOWS = ServiceCommand(
            "C:\\Program Files\\Java\\jdk-25\\bin\\javaw.exe", "C:\\Program Files\\STFU-OK Playlistservice\\stfu-ok-playlistservice.jar",
            "C:\\Users\\YOUR-NAME\\AppData\\Roaming\\stfu-ok-playlistservice",
        )
        val OTHER_INIT_FILES = listOf(
            "openrc/stfu-ok-playlistservice", "runit/run", "s6/run", "dinit/stfu-ok-playlistservice", "sysv/stfu-ok-playlistservice",
            "freebsd/stfu_ok_playlistservice",
        )
    }
}
