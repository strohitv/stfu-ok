package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.EventType
import kotlin.test.Test
import kotlin.test.assertEquals

class VideoQueuingTest {

    private val queue = InMemoryQueueRepository()
    private val events = EventBus(MutableClock())
    private val scripts = FakeScriptPort()
    private val template = Template(TemplateId(1), TestAccounts.A.id, name = "LP", title = "Folge <<<episode>>>", cleanupScript = "clean")
    private val templates = InMemoryTemplateRepository(template)
    private val videos = testVideoQueuing(queue, events, templates, scripts)

    /** DEC Q33c: a queued video carries the details its template gives it. */
    @Test
    fun aQueuedVideoCarriesTheDetailsOfItsTemplate() {
        val added = videos.add(template, "/videos/a.mp4")

        assertEquals("Folge episode!", queue.find(added.id)!!.details.title)
    }

    /** DEC Q39e: the session of the evaluation is kept for the video until it leaves the queue. */
    @Test
    fun theSessionOfTheEvaluationIsKeptUntilTheVideoLeavesTheQueue() {
        val added = videos.add(template, "/videos/a.mp4")
        val keptOpen = !scripts.sessions.single().closed

        events.publish(EventType.QUEUE_ENTRY_REMOVED, "queueEntry:${added.id.value}", added.accountId)

        assertEquals(listOf(true, true), listOf(keptOpen, scripts.sessions.single().closed))
    }
}
