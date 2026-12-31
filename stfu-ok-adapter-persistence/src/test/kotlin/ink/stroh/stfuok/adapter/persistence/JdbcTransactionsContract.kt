package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.testkit.TestAccounts
import org.junit.jupiter.api.AfterEach
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** spec/11 "wrap related changes in transactions", DEC Q71. */
abstract class JdbcTransactionsContract {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val dataSource by lazy { vendor.seeded() }
    private val queue by lazy { JdbcQueueRepository(Database(dataSource)) }
    private val archive by lazy { JdbcArchiveRepository(Database(dataSource)) }
    private val transactions by lazy { JdbcTransactions(Database(dataSource)) }

    @AfterEach
    fun close() = dataSource.close()

    private fun archived() = archive.query(null, PageRequest(0, 10)).total

    @Test
    fun aFailureRollsBackTheChangesOfEveryRepository() {
        val queued = queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/a.mp4"))
        var changedInside = 0

        val failure = assertFails {
            transactions.inTransaction {
                archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/a.mp4", TemplateId(1), Instant.EPOCH))
                queue.remove(queued.id)
                changedInside = archived()
                error("crash")
            }
        }

        assertEquals("crash", failure.message)
        assertEquals(1, changedInside)
        assertEquals(queued to 0, queue.find(queued.id) to archived())
    }

    /** A transaction inside another joins it: the inner changes go when the outer one fails. */
    @Test
    fun aNestedTransactionJoinsTheOuterOne() {
        val failure = assertFails {
            transactions.inTransaction {
                transactions.inTransaction { archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/a.mp4", null, Instant.EPOCH)) }
                error("crash after the inner transaction")
            }
        }

        assertEquals("crash after the inner transaction" to 0, failure.message to archived())
    }
}
