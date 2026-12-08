package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.QueueService
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import kotlin.test.Test
import kotlin.test.assertEquals

class QueueServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val events = EventBus(MutableClock())
    private val templateOfA = Template(TemplateId(1), TestAccounts.A.id)
    private val templateOfB = Template(TemplateId(2), TestAccounts.B.id)
    private val repository = InMemoryQueueRepository()
    private val service = QueueService(repository, InMemoryTemplateRepository(templateOfA, templateOfB), events)

    @Test
    fun anEnqueuedVideoBelongsToTheAccountOfItsTemplate() {
        val added = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()

        assertEquals(TestAccounts.B.id, added.accountId)
        assertEquals(listOf(added), service.list(caller, QueueQuery()).orFail().items)
    }
}
