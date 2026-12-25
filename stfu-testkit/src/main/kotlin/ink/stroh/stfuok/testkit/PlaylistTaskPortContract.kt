package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskState
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Contract every [PlaylistTaskPort] fulfils (PS8 P1): the fake and the adapter on the PS6 client. */
abstract class PlaylistTaskPortContract {
    /** A port whose service has the YouTube channel [LINKED] linked. */
    protected abstract fun port(): PlaylistTaskPort

    /** A port without a connection to a service. */
    protected abstract fun notSetUp(): PlaylistTaskPort

    protected val video = "dQw4w9WgXcQ"
    protected val playlist = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"
    protected val otherPlaylist = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efde"

    /** Far ahead, so a real service's timer never runs the task during a test. */
    protected val planned: Instant = Instant.parse("2099-01-01T10:00:00Z")

    private fun <T> ok(result: PlaylistTaskResult<T>): T = assertIs<PlaylistTaskResult.Done<T>>(result, "$result").value

    @Test
    fun aLinkedChannelIsFoundByItsYouTubeIdAndAnUnknownOneIsNot() {
        val port = port()

        assertEquals(true, ok(port.channelOf(LINKED)) != null)
        assertEquals(null, ok(port.channelOf("UC-unknown")))
    }

    @Test
    fun aTaskIsCreatedUpdatedAndDeleted() {
        val port = port()
        val channel = ok(port.channelOf(LINKED))!!

        val task = ok(port.create(channel, video, playlist, planned))
        val open = ok(port.state(task))
        ok(port.update(task, video, otherPlaylist, planned.plusSeconds(60)))
        ok(port.delete(task))

        assertEquals(PlaylistTaskState(false, playlist), open)
        assertIs<PlaylistTaskResult.Refused>(port.state(task))
    }

    @Test
    fun withoutAConnectionEveryCallIsNotSetUp() {
        val port = notSetUp()

        assertEquals(
            List(5) { PlaylistTaskResult.NotSetUp },
            listOf(port.channelOf(LINKED), port.create(1, video, playlist, null), port.update(1, video, playlist, null), port.delete(1), port.state(1)),
        )
    }

    companion object {
        const val LINKED = "UC-1"
    }
}
