package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult

/** Chooses how this computer shuts down, once at startup (ADD 8, DEC H3-H6). */
object ShutdownChoice {
    /**
     * Windows: shutdown.exe below %SystemRoot%; macOS: osascript; Linux: logind when it answers on the system bus
     * ([logind] gives its CanPowerOff answer). A missing program, no logind or another system gives a shutdown that
     * only fails. [exists] checks a file. Logs the choice to [log].
     */
    fun choose(
        osName: String,
        environment: Map<String, String>,
        exists: (String) -> Boolean,
        logind: () -> Result<String>,
        log: System.Logger,
    ): Shutdown {
        val os = osName.lowercase()
        val choice: Shutdown = when {
            os.startsWith("windows") -> {
                val windows = CommandShutdown.windows(environment["SystemRoot"] ?: "C:\\Windows")
                program(windows, osName, exists)
            }
            os.startsWith("mac") -> program(CommandShutdown.macOs(), osName, exists)
            os.startsWith("linux") -> logind().fold(
                { answer -> LogindShutdown().also { log.log(System.Logger.Level.INFO, "Shutdown through logind (CanPowerOff: {0})", answer) } },
                { unsupported("shutdown not supported on $osName: ${it.message}") },
            )
            else -> unsupported("shutdown not supported on $osName")
        }
        when (choice) {
            is Unsupported -> log.log(System.Logger.Level.INFO, "Shutdown is not supported: {0}", choice.reason)
            is CommandShutdown -> log.log(System.Logger.Level.INFO, "Shutdown through {0}", choice.command.first())
        }
        return choice
    }

    private fun program(shutdown: CommandShutdown, osName: String, exists: (String) -> Boolean): Shutdown {
        val program = shutdown.command.first()
        return if (exists(program)) shutdown else unsupported("shutdown not supported on $osName: $program is missing")
    }

    private fun unsupported(reason: String) = Unsupported(reason)

    /** DEC H6: never shuts down, says why. */
    private class Unsupported(val reason: String) : Shutdown {
        override fun shutDown() = EndActionResult.Failed(reason)
    }
}
