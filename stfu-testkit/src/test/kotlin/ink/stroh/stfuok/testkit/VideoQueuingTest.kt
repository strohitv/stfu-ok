package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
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
}
