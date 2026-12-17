package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.ScriptSessions
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScriptSessionsTest {

    private val scripts = FakeScriptPort()
    private val log = RecordingLogger()
    private val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
    private val template = Template(TemplateId(1), TestAccounts.A.id, name = "LP", preparationScript = "prepare", title = "<<<title>>>", cleanupScript = "clean")
    private val events = EventBus(MutableClock())
    private val sessions = ScriptSessions(evaluator, InMemoryTemplateRepository(template), events)
    private val entry = QueueEntry(TestAccounts.A.id, template.id, "/videos/a.mp4").copy(id = QueueEntryId(5))

    /** ADD 1, SC13: the cleanup script continues the session of the video, then the session ends. */
    @Test
    fun theCleanupScriptRunsOnTheKeptSessionWhichThenCloses() {
        sessions.keep(entry.id, evaluator.evaluate(template, entry.videoFile).session)

        sessions.cleanup(entry)

        val session = scripts.sessions.single()
        assertEquals(listOf("prepare", "title", "clean"), session.ran)
        assertTrue(session.closed)
    }

    /** SC13, DEC Q39e: after a restart the session is gone; preparation and fields run again before the cleanup. */
    @Test
    fun withoutAKeptSessionTheSessionIsRecreatedBeforeTheCleanup() {
        sessions.cleanup(entry)

        val session = scripts.sessions.single()
        assertEquals(listOf("prepare", "title", "clean"), session.ran)
        assertTrue(session.closed)
    }

    /** DEC Q177: a queued video of a template in the recycle bin still gets its session back, so its cleanup runs. */
    @Test
    fun aTemplateInTheRecycleBinStillRecreatesTheSessionOfItsQueuedVideo() {
        val binned = ScriptSessions(evaluator, InMemoryTemplateRepository(template.copy(removedAt = java.time.Instant.EPOCH)), events)

        binned.cleanup(entry)

        assertEquals(listOf("prepare", "title", "clean"), scripts.sessions.single().ran)
    }

    /** DEC Q39e: an entry that leaves the queue takes its session along. */
    @Test
    fun theSessionOfAnEntryThatLeavesTheQueueIsClosed() {
        sessions.keep(entry.id, evaluator.evaluate(template, entry.videoFile).session)

        events.publish(EventType.QUEUE_ENTRY_REMOVED, "queueEntry:${entry.id.value}", entry.accountId)
        sessions.cleanup(entry)

        assertEquals(listOf(true, true), scripts.sessions.map { it.closed })
    }

    /** DEC QL14: a failing cleanup script is only logged; the session still closes. */
    @Test
    fun aFailingCleanupScriptIsLoggedAndTheSessionStillCloses() {
        scripts.outcomes["clean"] = ScriptOutcome.RuntimeError("disk full")

        sessions.cleanup(entry)

        assertEquals(listOf("WARNING Template LP, cleanup script: runtime error: disk full"), log.entries)
        assertTrue(scripts.sessions.single().closed)
    }
}
