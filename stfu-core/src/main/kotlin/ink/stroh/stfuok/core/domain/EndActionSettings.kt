package ink.stroh.stfuok.core.domain

/**
 * The stored configuration of the command line and script end actions (DEC Q118, Q121, I2); which end action a run
 * takes is chosen per run and never stored (Q47d). Empty text means "not set".
 */
data class EndActionSettings(
    val commandLine: String = "",
    val closeAppWhenCommandStarts: Boolean = false,
    val scriptPath: String = "",
    val closeAppWhenScriptStarts: Boolean = false,
)
