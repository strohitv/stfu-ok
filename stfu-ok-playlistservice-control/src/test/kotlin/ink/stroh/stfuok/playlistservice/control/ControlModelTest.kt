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
            listOf(listOf("/jdk/bin/java", "-jar", "/opt/stfu/stfu-ok-playlistservice.jar", "--stfuok.playlistservice.folder=/data/stfu-ok-playlistservice")),
            launched.map { command -> command.map { it.replace('\\', '/') } },
        )
    }

    /** PS11 test 2 (DEC Q373 a): with the box ticked, the first showing starts the stopped service once; never again. */
    @Test
    fun theFirstShowingStartsTheStoppedServiceOnceWhenTheBoxIsTicked() {
        val starting = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, starter = starter, startWithWindow = { true },
        ) { state }
        starting.shown()
        val first = launched.size
        starting.hidden()

        starting.shown()

        assertEquals(1 to 1, first to launched.size)
    }

    /** PS11 test 3 (DEC Q373 a): nothing starts unticked, while it runs or is unreachable, or for another service. */
    @Test
    fun theWindowStartsNothingUntickedRunningUnreachableOrForAnotherService() {
        fun showFirstTime(ticked: Boolean, current: LocalServiceState, shown: ServiceTarget) = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { shown }, starter = starter, startWithWindow = { ticked },
        ) { current }.shown()
        val other = ServiceTarget.Other("playlists.example.org", null, OtherServiceKey { error("not used") })

        showFirstTime(false, LocalServiceState.Stopped, target)
        showFirstTime(true, LocalServiceState.Running("1.2.3"), target)
        showFirstTime(true, LocalServiceState.Unreachable, target)
        showFirstTime(true, LocalServiceState.Stopped, other)

        assertEquals(emptyList(), launched)
    }

    /** PS11 tests 4 and 5 (P4, P6): the window's start goes through the manager, and its failure is told as by "Starten". */
    @Test
    fun theWindowsStartUsesTheManagerAndTellsAFailureLikeStarten() {
        val managed = mutableListOf<String>()
        val setup = object : ink.stroh.stfuok.playlistservice.setup.ServiceSetup {
            override fun state() = ink.stroh.stfuok.playlistservice.setup.SetupState(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER)
            override fun setUpUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = Result.success(Unit)
            override fun removeUser() = Result.success(Unit)
            override fun start() = Result.failure<Unit>(IllegalStateException("refused")).also { managed += "start" }
            override fun stop() = Result.success(Unit)
        }
        val managedModel = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, starter = starter, setup = setup, startWithWindow = { true },
        ) { LocalServiceState.Stopped }.apply { tell = { told += it } }
        serviceJar = null
        val withoutJar = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, starter = starter, startWithWindow = { true },
        ) { LocalServiceState.Stopped }.apply { tell = { told += it } }

        managedModel.shown()
        withoutJar.shown()

        assertEquals(listOf("start"), managed)
        assertEquals(emptyList(), launched)
        assertEquals(listOf("refused", ControlTexts(Locale.GERMAN).text("start.noJar")), told)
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

    /** PS9 item 34: the setup actions of the service on this computer follow the state of its setup. */
    @Test
    fun theSetupActionsFollowTheStateOfTheSetup() {
        val setup = RecordingSetup()
        val command = ink.stroh.stfuok.playlistservice.setup.ServiceCommand("java", "service.jar", "service")
        val controlled = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, setup = setup, command = { command },
        ) { state }
        fun offered(kind: ink.stroh.stfuok.playlistservice.setup.SetupKind, stale: Boolean = false): List<ControlModel.SetupAction> {
            setup.current = ink.stroh.stfuok.playlistservice.setup.SetupState(kind, stale)
            controlled.refresh()
            return controlled.setupActions.toList()
        }

        assertEquals(listOf(ControlModel.SetupAction.SET_UP_USER, ControlModel.SetupAction.SET_UP_SYSTEM), offered(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE))
        assertEquals(listOf(ControlModel.SetupAction.SWITCH_TO_SYSTEM, ControlModel.SetupAction.REMOVE), offered(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER))
        assertEquals(
            listOf(ControlModel.SetupAction.SWITCH_TO_SYSTEM, ControlModel.SetupAction.REMOVE, ControlModel.SetupAction.RENEW),
            offered(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER, stale = true),
        )
        assertEquals(listOf(ControlModel.SetupAction.SWITCH_TO_USER, ControlModel.SetupAction.REMOVE), offered(ink.stroh.stfuok.playlistservice.setup.SetupKind.SYSTEM))
        target = ServiceTarget.Other("playlists.example.org", null, OtherServiceKey { error("not used") })
        assertEquals(emptyList(), offered(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE))
    }

    /** PS9 item 34: each action runs through the setup; removing asks first, a failure is told. */
    @Test
    fun eachSetupActionRunsThroughTheSetup() {
        val setup = RecordingSetup()
        val command = ink.stroh.stfuok.playlistservice.setup.ServiceCommand("java", "service.jar", "service")
        val asked = mutableListOf<String>()
        var answer = false
        val controlled = ControlModel(
            ControlTexts(Locale.GERMAN), direct, direct, ticker, { target }, setup = setup, command = { command },
        ) { state }.apply { tell = { told += it }; ask = { asked += it; answer } }
        fun run(kind: ink.stroh.stfuok.playlistservice.setup.SetupKind, action: ControlModel.SetupAction) {
            setup.current = ink.stroh.stfuok.playlistservice.setup.SetupState(kind)
            controlled.runSetup(action)
        }

        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE, ControlModel.SetupAction.SET_UP_USER)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE, ControlModel.SetupAction.SET_UP_SYSTEM)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER, ControlModel.SetupAction.SWITCH_TO_SYSTEM)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.SYSTEM, ControlModel.SetupAction.SWITCH_TO_USER)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER, ControlModel.SetupAction.RENEW)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.SYSTEM, ControlModel.SetupAction.RENEW)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER, ControlModel.SetupAction.REMOVE)
        answer = true
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.USER, ControlModel.SetupAction.REMOVE)
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.SYSTEM, ControlModel.SetupAction.REMOVE)
        setup.failure = "abgelehnt"
        run(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE, ControlModel.SetupAction.SET_UP_SYSTEM)

        assertEquals(
            listOf(
                "setUpUser service.jar", "setUpSystem service.jar", "switchToSystem service.jar", "switchToUser service.jar",
                "setUpUser service.jar", "setUpSystem service.jar", "removeUser", "removeSystem", "setUpSystem service.jar",
            ),
            setup.calls,
        )
        assertEquals(List(3) { "Soll der Playlistservice nicht mehr als Dienst dieses Computers laufen? Er wird dafür gestoppt." }, asked)
        assertEquals(listOf("Die Einrichtung als Dienst ist fehlgeschlagen: abgelehnt"), told)
    }

    /** A setup that records what is asked of it; [current] is its state. */
    private class RecordingSetup : ink.stroh.stfuok.playlistservice.setup.ServiceSetup {
        var current = ink.stroh.stfuok.playlistservice.setup.SetupState(ink.stroh.stfuok.playlistservice.setup.SetupKind.NONE)
        var failure: String? = null
        val calls = mutableListOf<String>()
        private fun record(call: String): Result<Unit> = (failure?.let { Result.failure<Unit>(ink.stroh.stfuok.playlistservice.setup.SetupException(it)) } ?: Result.success(Unit)).also { calls += call }
        override fun state() = current
        override fun setUpUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = record("setUpUser ${command.jar}")
        override fun removeUser() = record("removeUser")
        override fun setUpSystem(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = record("setUpSystem ${command.jar}")
        override fun removeSystem() = record("removeSystem")
        override fun switchToSystem(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = record("switchToSystem ${command.jar}")
        override fun switchToUser(command: ink.stroh.stfuok.playlistservice.setup.ServiceCommand) = record("switchToUser ${command.jar}")
        override fun start() = record("start")
        override fun stop() = record("stop")
    }
}
