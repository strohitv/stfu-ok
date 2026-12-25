package ink.stroh.stfuok.playlistservice.setup

import ink.stroh.stfuok.playlistservice.api.SettingsChangeJson
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS9 items 19-21 (DEC Q306): the control program and stfu-ok ask when they show a service on this computer that is not set up. */
class ConnectedSetupQuestionTest {
    private val service = FakePlaylistServiceClient()
    private var state = SetupState(SetupKind.NONE)
    private val setups = mutableListOf<ServiceCommand>()
    private val setup = object : ServiceSetup {
        override fun state() = state
        override fun setUpUser(command: ServiceCommand) = Result.success(Unit).also { setups += command }
        override fun removeUser() = Result.success(Unit)
        override fun start() = Result.success(Unit)
        override fun stop() = Result.success(Unit)
        override fun setUpSystem(command: ServiceCommand) = Result.success(Unit).also { setups += command.copy(folder = "system") }
    }
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private fun question(setup: ServiceSetup? = this.setup, command: ServiceCommand? = this.command) = ConnectedSetupQuestion(setup, command)

    @Test
    fun itIsAskedOnlyForANotSetUpServiceThatStillAsks() {
        val asks = question().due(service)
        state = SetupState(SetupKind.USER)
        val setUp = question().due(service)
        state = SetupState(SetupKind.NONE)
        service.changeSettings(SettingsChangeJson(setupQuestion = "NEVER"))

        assertEquals(listOf(true, false, false), listOf(asks, setUp, question().due(service)))
        assertEquals(false, question(command = null).due(service))
        assertEquals(false, question(setup = null).due(service))
    }

    @Test
    fun aUserServiceStopsTheServiceStartedByHandAndSetsItUp() {
        val result = question().answer(ConnectedSetupQuestion.Choice.USER, service)

        assertEquals(Result.success(Unit), result)
        assertEquals(true, service.stopped)
        assertEquals(listOf(command), setups)
    }

    @Test
    fun noChangesNothingAndDontAskAgainIsStoredInTheServicesSettings() {
        question().answer(ConnectedSetupQuestion.Choice.NO, service)
        val afterNo = service.settings()
        question().answer(ConnectedSetupQuestion.Choice.NEVER, service)

        assertEquals("ASK", (afterNo as ink.stroh.stfuok.playlistservice.client.ClientResult.Success).value.setupQuestion)
        assertEquals("NEVER", (service.settings() as ink.stroh.stfuok.playlistservice.client.ClientResult.Success).value.setupQuestion)
        assertEquals(emptyList(), setups)
    }

    @Test
    fun theQuestionAndItsButtonsSpeakGermanAndEnglishAndOnlyThisComputerCounts() {
        assertEquals(
            listOf("Benutzerdienst", "Systemdienst", "Nein", "Nicht mehr fragen"),
            ConnectedSetupQuestion.Choice.entries.map { SetupTexts(Locale.GERMAN).text(it.textKey) },
        )
        assertEquals(listOf("User service", "System service", "No", "Don't ask again"), ConnectedSetupQuestion.Choice.entries.map { SetupTexts(Locale.ENGLISH).text(it.textKey) })
        assertEquals(
            listOf(true, true, true, true, false),
            listOf("localhost", "127.0.0.1:45892", "[::1]:8443", "https://localhost/", "pi.local").map(ConnectedSetupQuestion::isThisComputer),
        )
    }

    @Test
    fun aSystemServiceStopsTheServiceStartedByHandAndSetsItUpAsSystemService() {
        question().answer(ConnectedSetupQuestion.Choice.SYSTEM, service)

        assertEquals(true, service.stopped)
        assertEquals(listOf(command.copy(folder = "system")), setups)
    }
}
