package ink.stroh.stfuok.playlistservice.setup

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS9 items 14-18 (DEC Q306, Q326, Q328): the setup question in the terminal of a service started by hand. */
class SetupQuestionTest {
    private val none = SetupState(SetupKind.NONE)

    @Test
    fun itIsAskedOnlyInATerminalNotByAManagerWithAskSetAndWithoutADefinition() {
        fun asks(terminal: Boolean = true, args: List<String> = emptyList(), env: Map<String, String> = emptyMap(), setting: String? = "ask", state: SetupState = none) =
            SetupQuestion.due(terminal, args, env, setting, state)

        assertEquals(
            listOf(true, false, false, false, false, false, false, true),
            listOf(
                asks(),
                asks(terminal = false),
                asks(args = listOf(ServiceCommand.MANAGED)),
                asks(env = mapOf("INVOCATION_ID" to "abc")),
                asks(env = mapOf("XPC_SERVICE_NAME" to "ink.stroh.stfu-ok-playlistservice")),
                asks(setting = "never"),
                asks(state = SetupState(SetupKind.USER)),
                asks(setting = null),
            ),
        )
    }

    private val written = mutableListOf<String>()
    private val setups = mutableListOf<ServiceCommand>()
    private var nevers = 0
    private val setup = object : ServiceSetup {
        var fails = false
        override fun state() = none
        override fun setUpUser(command: ServiceCommand): Result<Unit> { setups += command; return if (fails) Result.failure(SetupException("no bus")) else Result.success(Unit) }
        override fun removeUser() = Result.success(Unit)
        override fun start() = Result.success(Unit)
        override fun stop() = Result.success(Unit)
        override fun setUpSystem(command: ServiceCommand): Result<Unit> { setups += command.copy(folder = "system"); return Result.success(Unit) }
    }
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")

    private fun ask(locale: Locale, vararg answers: String?): SetupQuestion.Outcome {
        val input = ArrayDeque(answers.toList())
        return SetupQuestion(SetupTexts(locale), { input.removeFirstOrNull() }, { written += it }, setup, command) { nevers++ }.ask()
    }

    @Test
    fun theQuestionOffersItsAnswersInTheSystemsLanguageAndAsksAgainOnAnUnknownOne() {
        val outcome = ask(Locale.GERMAN, "x", "n")
        ask(Locale.ENGLISH, "n")

        assertEquals(SetupQuestion.Outcome.CONTINUE, outcome)
        assertEquals(
            listOf(
                "Soll der Playlistservice als Dienst dieses Computers laufen? [b]enutzerdienst / [s]ystemdienst / [n]ein / nicht [m]ehr fragen: ",
                "Soll der Playlistservice als Dienst dieses Computers laufen? [b]enutzerdienst / [s]ystemdienst / [n]ein / nicht [m]ehr fragen: ",
                "Should the playlist service run as a service of this computer? [u]ser service / [s]ystem service / [n]o / [d]on't ask again: ",
            ),
            written,
        )
    }

    @Test
    fun aUserServiceIsSetUpAndThisStartEnds() {
        val outcome = ask(Locale.GERMAN, "b")

        assertEquals(SetupQuestion.Outcome.EXIT, outcome)
        assertEquals(listOf(command), setups)
        assertEquals("Der Playlistservice ist jetzt ein Benutzerdienst und läuft schon. Dieser Start endet hier.", written.last())
    }

    @Test
    fun aFailedSetupSaysWhyAndTheServiceStartsAnyway() {
        setup.fails = true

        val outcome = ask(Locale.GERMAN, "b")

        assertEquals(SetupQuestion.Outcome.CONTINUE, outcome)
        assertEquals("Der Benutzerdienst konnte nicht eingerichtet werden: no bus", written.last())
    }

    @Test
    fun noGoesOnAndDontAskAgainIsStored() {
        val no = ask(Locale.GERMAN, "n")
        val never = ask(Locale.GERMAN, "m")
        val endOfInput = ask(Locale.GERMAN, null)

        assertEquals(listOf(SetupQuestion.Outcome.CONTINUE, SetupQuestion.Outcome.CONTINUE, SetupQuestion.Outcome.CONTINUE), listOf(no, never, endOfInput))
        assertEquals(1, nevers)
        assertEquals(emptyList(), setups)
    }

    @Test
    fun onLinuxTheNewUserServiceIsOfferedToRunWithoutALogin(@org.junit.jupiter.api.io.TempDir home: java.nio.file.Path) {
        val runner = RecordingRunner()
        val linux = LinuxSetup(home.resolve(".config"), home.resolve("etc"), "marco", runner)
        val input = ArrayDeque(listOf("b", "j"))

        SetupQuestion(SetupTexts(Locale.GERMAN), { input.removeFirstOrNull() }, { written += it }, linux, command) { nevers++ }.ask()

        assertEquals("Soll er auch ohne Anmeldung laufen (zum Beispiel auf einem Server)? [j]a / [n]ein: ", written[1])
        assertEquals("loginctl enable-linger marco", runner.lines().last())
    }

    /** PS9 item 35: "Systemdienst" uses the same setup as the control program. */
    @Test
    fun aSystemServiceIsSetUpThroughTheSameSetup() {
        val outcome = ask(Locale.GERMAN, "s")

        assertEquals(SetupQuestion.Outcome.EXIT, outcome)
        assertEquals(listOf(command.copy(folder = "system")), setups)
        assertEquals("Der Playlistservice ist jetzt ein Systemdienst und läuft schon. Dieser Start endet hier.", written.last())
    }
}
