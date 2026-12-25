package ink.stroh.stfuok.playlistservice.setup

/**
 * DEC Q306 (a), Q326, Q328: the question "als Dienst dieses Computers einrichten?" in the terminal of a service
 * started by hand. [read] gives the next answer line (null at the end of input), [write] prints; "nicht mehr fragen"
 * goes to [storeNever] (setup-question=never in the service's settings).
 */
class SetupQuestion(
    private val texts: SetupTexts,
    private val read: () -> String?,
    private val write: (String) -> Unit,
    private val setup: ServiceSetup,
    private val command: ServiceCommand,
    private val storeNever: () -> Unit,
) {
    enum class Outcome { CONTINUE, EXIT }

    fun ask(): Outcome {
        while (true) {
            write(texts.text("question.terminal"))
            val answer = read()?.trim()?.lowercase() ?: return Outcome.CONTINUE
            when (answer) {
                texts.text("answer.user") -> return setUpUser()
                texts.text("answer.system") -> return setUpSystem()
                texts.text("answer.no") -> return Outcome.CONTINUE
                texts.text("answer.never") -> return Outcome.CONTINUE.also { storeNever() }
            }
        }
    }

    private fun setUpUser(): Outcome = setup.setUpUser(command).fold(
        {
            offerLinger()
            Outcome.EXIT.also { write(texts.text("result.userSetUp")) }
        },
        { failure -> Outcome.CONTINUE.also { write(texts.text("result.userFailed", failure.message.orEmpty())) } },
    )

    /** PS9 item 35: the system service asks for administrator rights through the system's own prompt. */
    private fun setUpSystem(): Outcome = setup.setUpSystem(command).fold(
        { Outcome.EXIT.also { write(texts.text("result.systemSetUp")) } },
        { failure -> Outcome.CONTINUE.also { write(texts.text("result.systemFailed", failure.message.orEmpty())) } },
    )

    /** DEC Q304: on Linux a user service runs without a login only with lingering, which is offered here. */
    private fun offerLinger() {
        val linux = setup as? LinuxSetup ?: return
        write(texts.text("question.linger"))
        if (read()?.trim()?.lowercase() == texts.text("answer.yes")) {
            linux.enableLinger().onFailure { write(texts.text("result.lingerFailed", it.message.orEmpty())) }
        }
    }

    companion object {
        /** Asked only where the user is: a terminal, no service manager, setup-question=ask (or unset), no definition. */
        fun due(terminal: Boolean, args: List<String>, env: Map<String, String>, setting: String?, state: SetupState): Boolean =
            terminal && ServiceCommand.MANAGED !in args && MANAGER_VARIABLES.none { !env[it].isNullOrBlank() } &&
                (setting ?: "ask").equals("ask", ignoreCase = true) && state.kind == SetupKind.NONE

        /** systemd sets INVOCATION_ID for every unit it runs, launchd XPC_SERVICE_NAME (DEC Q326). */
        private val MANAGER_VARIABLES = listOf("INVOCATION_ID", "XPC_SERVICE_NAME")
    }
}
