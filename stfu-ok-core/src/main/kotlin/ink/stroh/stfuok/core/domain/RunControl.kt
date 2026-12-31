package ink.stroh.stfuok.core.domain

import java.time.Instant

/** What happens when a run has ended by itself (ADD 8, analysis/05 3.1, DEC Q47a); chosen per run (Q47d). */
/** What happens when a run ends (DEC Q47a); RUN_COMMAND and RUN_SCRIPT use the stored [EndActionSettings] (DEC Q114-Q121). */
enum class EndAction { NOTHING, CLOSE_PROGRAM, SHUT_DOWN, RUN_COMMAND, RUN_SCRIPT }

/**
 * Whether the upload routine runs, alone or with the AutoUploader, or finishes its job before it stops (Q47e); in
 * WATCHING the AutoUploader watches while the queue is stopped (DEC U1).
 */
enum class RunState { STOPPED, QUEUE_ONLY, AUTO_UPLOADER, FINISHING, WATCHING }

/** The run as the UI shows it; [endActionDueAt] while a shutdown waits (DEC Q47b). */
data class RunStatus(val state: RunState, val endAction: EndAction = EndAction.NOTHING, val endActionDueAt: Instant? = null)
