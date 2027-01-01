package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import ink.stroh.stfuok.testkit.TestAccounts
import ink.stroh.stfuok.testkit.WatchPathRepositoryContract
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.simple.JdbcClient
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

abstract class JdbcWatchPathRepositoryContract : WatchPathRepositoryContract() {
    /** The database the contract runs on. */
    protected abstract val vendor: TestVendor

    private val database by lazy { vendor.seeded() }

    @AfterEach
    fun close() = database.close()

    override fun createRepository(): WatchPathRepository = JdbcWatchPathRepository(JdbcClient.create(database))

    /** DEC Q69: enum columns have no CHECK; a value the app does not know fails reading with a clear message. */
    @Test
    fun anUnknownEnumValueFailsReadingWithAClearMessage() {
        val repository = createRepository()
        JdbcClient.create(database).sql(
            """
            INSERT INTO watch_path (account_id, template_id, directory, filter_patterns, search_recursively, include_hidden,
                inactive, search_order, move_after_upload)
            VALUES (?, 1, '/videos', '*.mp4', FALSE, FALSE, FALSE, 'SIDEWAYS', FALSE)
            """,
        ).param(TestAccounts.A.id.value).update()

        val failure = assertFailsWith<IllegalStateException> { repository.findAll() }

        assertEquals("Unknown SearchOrder value 'SIDEWAYS' in the database", failure.message)
    }
}
