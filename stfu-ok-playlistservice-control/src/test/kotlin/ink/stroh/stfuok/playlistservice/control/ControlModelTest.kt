package ink.stroh.stfuok.playlistservice.control

import java.time.Duration
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The control program's window model (PS7c): the state line of the service and its actions. */
class ControlModelTest {
    private val direct = Executor { it.run() }
    private val ticker = ManualTicker()
    private var state: LocalServiceState = LocalServiceState.Stopped
    private var target: ServiceTarget = ServiceTarget.Local(java.nio.file.Path.of("service"))
    private val opened = mutableListOf<java.nio.file.Path>()
    private val told = mutableListOf<String>()
    private val launched = mutableListOf<List<String>>()
    private var serviceJar: java.nio.file.Path? = java.nio.file.Path.of("/opt/stfu/stfu-ok-playlistservice.jar")
    private val starter = ServiceStarter(java.nio.file.Path.of("/jdk/bin/java"), { serviceJar }) { launched += it }
    private val model = ControlModel(ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, folders = { opened.add(it) }, starter = starter) { state }
        .apply { tell = { told += it } }

    @Test
    fun whileShownTheStateIsCheckedEveryTenSeconds() {
        model.shown()
        val first = model.state.get()
        state = LocalServiceState.Running("1.2.3")
        ticker.tick()
        val periods = ticker.periods
        model.hidden()

        assertEquals(listOf("läuft nicht", "läuft (Version 1.2.3)"), listOf(first, model.state.get()))
        assertEquals(listOf(Duration.ofSeconds(10)), periods)
        assertEquals(emptyList(), ticker.periods)
    }

    @Test
    fun startStopAndTheLogFolderAreOfferedOnlyForTheServiceOnThisComputer() {
        model.refresh()
        val local = model.localActions.get()
        target = ServiceTarget.Other("playlists.example.org", null, OtherServiceKey { error("not used") })

        model.refresh()

        assertEquals(true to false, local to model.localActions.get())
    }

    @Test
    fun theLogFolderOfTheLocalServiceOpensOrItsAbsenceIsSaid(@org.junit.jupiter.api.io.TempDir folder: java.nio.file.Path) {
        target = ServiceTarget.Local(folder)
        model.openLogs()
        java.nio.file.Files.createDirectories(folder.resolve("logs"))

        model.openLogs()

        assertEquals(listOf(folder.resolve("logs")), opened)
        assertEquals(listOf("Der Playlistservice hat noch kein Logverzeichnis: ${folder.resolve("logs")}"), told)
    }

    @Test
    fun startingRunsTheServiceJarWithItsFolderOnlyWhileItIsNotRunning() {
        target = ServiceTarget.Local(java.nio.file.Path.of("/data/stfu-ok-playlistservice"))
        model.start()
        state = LocalServiceState.Running("1.2.3")
        model.start()

        assertEquals(
            listOf(listOf("/jdk/bin/java", "-jar", "/opt/stfu/stfu-ok-playlistservice.jar", "--stfu.playlistservice.folder=/data/stfu-ok-playlistservice")),
            launched.map { command -> command.map { it.replace('\\', '/') } },
        )
    }

    @Test
    fun stoppingAsksFirstThenStopsTheServiceAndShowsItsNewState(@org.junit.jupiter.api.io.TempDir folder: java.nio.file.Path) {
        val service = ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient(version = "1.2.3")
        java.nio.file.Files.writeString(folder.resolve("access-key"), service.accessKey)
        val asked = mutableListOf<String>()
        var answer = false
        val stopping = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { ServiceTarget.Local(folder) }, clients = { service },
        ) { ServiceTarget.state(it) { service } }.apply { ask = { asked += it; answer } }

        stopping.stop()
        val kept = service.stopped
        answer = true
        stopping.stop()

        assertEquals(false to true, kept to service.stopped)
        assertEquals(listOf("Den Playlistservice auf diesem Computer stoppen?", "Den Playlistservice auf diesem Computer stoppen?"), asked)
        assertEquals("läuft nicht", stopping.state.get())
    }

    /** PS9 item 13: a service set up with the system's manager starts and stops through it. */
    @Test
    fun aSetUpServiceStartsAndStopsThroughItsManager(@org.junit.jupiter.api.io.TempDir folder: java.nio.file.Path) {
        val managed = mutableListOf<String>()
        val setup = object : ink.stroh.stfuok.playlistservice.setup.ServiceSetup {
            override fun state() = ink.stroh.stfuok.playlistservice.setup.SetupState(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER)
            override fun setUpUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = Result.success(Unit)
            override fun removeUser() = Result.success(Unit)
            override fun start() = Result.success(Unit).also { managed += "start" }
            override fun stop() = Result.success(Unit).also { managed += "stop" }
        }
        val service = ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient()
        java.nio.file.Files.writeString(folder.resolve("access-key"), service.accessKey)
        val controlled = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { ServiceTarget.Local(folder) }, starter = starter, clients = { service }, setup = setup,
        ) { LocalServiceState.Stopped }.apply { ask = { true } }

        controlled.start()
        controlled.stop()

        assertEquals(listOf("start", "stop"), managed)
        assertEquals(emptyList(), launched)
        assertEquals(false, service.stopped)
    }
}
