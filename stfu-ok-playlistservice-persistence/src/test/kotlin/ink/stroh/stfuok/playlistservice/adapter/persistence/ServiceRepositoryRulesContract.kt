package ink.stroh.stfuok.playlistservice.adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistTask
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

/** PS3 test 10: what the database adds to the port contracts, on every vendor (P6, DEC Q69). */
abstract class ServiceRepositoryRulesContract {

    /** An empty database of the service, migrated. */
    protected abstract fun migratedDatabase(): HikariDataSource

    private val dataSource by lazy { migratedDatabase() }
    private val database by lazy { Database(dataSource) }
    private val channels by lazy { JdbcChannelRepository(database) }
    private val tasks by lazy { JdbcTaskRepository(database) }

    @AfterTest
    fun close() = dataSource.close()

    private val time = Instant.parse("2026-03-01T12:00:00Z")

    private fun task(channel: ChannelId) = PlaylistTask(TaskId.NEW, channel, "dQw4w9WgXcQ", "PL-1", time, changedAt = time)

    @Test
    fun idsAreNeverUsedAgainAfterADelete() {
        channels.add("A", "UC-1")
        val last = channels.add("B", "UC-2")
        val lastTask = tasks.add(task(last.id))
        tasks.delete(lastTask.id)
        channels.delete(last.id)

        assertTrue(channels.add("C", "UC-3").id.value > last.id.value, "a channel id was used again")
        assertTrue(tasks.add(task(channels.findByYouTubeChannelId("UC-1")!!.id)).id.value > lastTask.id.value, "a task id was used again")
    }

    @Test
    fun aSecondChannelWithTheSameYouTubeChannelIdIsRefused() {
        channels.add("A", "UC-1")

        assertFails { channels.add("A again", "UC-1") }
        assertEquals(1, channels.list().size)
    }

    @Test
    fun aTaskOfAnUnknownChannelIsRefused() {
        assertFails { tasks.add(task(ChannelId(999))) }
        assertEquals(emptyList(), tasks.list())
    }

    @Test
    fun anUnknownStoredStateOrErrorCodeIsRejectedWhenReadingNamingTheTask() {
        val channel = channels.add("A", "UC-1")
        val unknownState = tasks.add(task(channel.id))
        val unknownCode = tasks.add(task(channel.id))
        database.jdbc.sql("UPDATE task SET state = 'PAUSED' WHERE id = ?").param(unknownState.id.value).update()
        database.jdbc.sql("UPDATE task SET last_error_code = 'GONE', last_error_detail = 'x' WHERE id = ?").param(unknownCode.id.value).update()

        assertEquals(
            listOf(
                "Unknown value 'PAUSED' in task.state of task ${unknownState.id.value}",
                "Unknown value 'GONE' in task.last_error_code of task ${unknownCode.id.value}",
            ),
            listOf(unknownState, unknownCode).map { stored -> assertFails { tasks.find(stored.id) }.message },
        )
    }
}
