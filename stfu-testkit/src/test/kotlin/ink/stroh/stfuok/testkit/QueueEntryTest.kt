package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.testkit.TestAccounts.B
import kotlin.test.Test
import kotlin.test.assertEquals

class QueueEntryTest {

    @Test
    fun aNewQueueEntryBelongsToTheAccountOfItsTemplate() {
        val template = Template(TemplateId(7), B.id)

        val entry = QueueEntry.forTemplate(template, "/videos/clip.mp4")

        assertEquals(B.id, entry.accountId)
    }
}
