package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

/** Contract every [ArchiveRepository] implementation must fulfil (the fake and the real adapters). */
abstract class ArchiveRepositoryContract {

    protected abstract fun createRepository(): ArchiveRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun anAddedEntryGetsItsOwnIdAndIsFoundByIt() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountA, "/videos/2.mp4", templateId = null))

        assertEquals(entry(accountA, "/videos/1.mp4").copy(id = first.id), repository.find(first.id))
        assertEquals(entry(accountA, "/videos/2.mp4", templateId = null).copy(id = second.id), repository.find(second.id))
        assertEquals(2, setOf(first.id, second.id).size)
    }

    private fun entry(accountId: AccountId, videoFile: String, templateId: TemplateId? = TemplateId(1)) =
        ArchiveEntry(accountId, videoFile, templateId, Instant.parse("2026-01-02T03:04:05Z"))
}
