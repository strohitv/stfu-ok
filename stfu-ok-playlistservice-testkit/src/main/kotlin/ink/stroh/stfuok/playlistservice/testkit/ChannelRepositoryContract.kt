package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Contract every [ChannelRepository] implementation must fulfil (PS2 test 36; the real ones follow in PS3). */
abstract class ChannelRepositoryContract {

    protected abstract fun createRepository(): ChannelRepository

    @Test
    fun anAddedChannelGetsAnIdAndIsFoundByItAndByItsYouTubeChannelId() {
        val repository = createRepository()

        val first = repository.add("Strohi", "UC-1")
        val second = repository.add("Other", "UC-2")

        assertNotEquals(first.id, second.id)
        assertEquals(Channel(first.id, "Strohi", "UC-1", needsSignIn = false), first)
        assertEquals(first, repository.find(first.id))
        assertEquals(second, repository.findByYouTubeChannelId("UC-2"))
        assertNull(repository.findByYouTubeChannelId("UC-3"))
        assertNull(repository.find(ChannelId(-1)))
    }

    @Test
    fun channelsAreListedInTheOrderTheyWereAdded() {
        val repository = createRepository()
        val first = repository.add("B", "UC-1")
        val second = repository.add("A", "UC-2")

        assertEquals(listOf(first, second), repository.list())
    }

    @Test
    fun anUpdateChangesTitleAndSignInState() {
        val repository = createRepository()
        val channel = repository.add("Strohi", "UC-1")
        val changed = channel.copy(title = "Strohi TV", needsSignIn = true)

        repository.update(changed)

        assertEquals(changed, repository.find(channel.id))
    }

    @Test
    fun aDeletedChannelIsGone() {
        val repository = createRepository()
        val channel = repository.add("Strohi", "UC-1")
        val kept = repository.add("Other", "UC-2")

        repository.delete(channel.id)

        assertNull(repository.find(channel.id))
        assertEquals(listOf(kept), repository.list())
    }
}
