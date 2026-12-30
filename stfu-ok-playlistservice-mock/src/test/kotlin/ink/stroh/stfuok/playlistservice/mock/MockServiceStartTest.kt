package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.playlistservice.core.application.ChannelService
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryChannelRepository
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTaskRepository
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** CS7a3 test 2 (P3): the mock service has the test channel from the start, and only once. */
class MockServiceStartTest {
    private val channels = ChannelService(MockYouTube(), InMemoryChannelRepository(), InMemoryTokenStore(), InMemoryTaskRepository()) {}

    private fun titles() = assertIs<UseCaseResult.Success<List<ink.stroh.stfuok.playlistservice.core.domain.Channel>>>(channels.channels()).value.map { it.title }

    @Test
    fun withNoChannelTheTestChannelIsLinked() {
        MockServiceStart(channels).linkTestChannel()

        assertEquals(listOf("stfu-ok Testkanal (Mock)"), titles())
    }

    @Test
    fun withTheChannelThereNothingIsLinkedAgain() {
        MockServiceStart(channels).linkTestChannel()
        MockServiceStart(channels).linkTestChannel()

        assertEquals(listOf("stfu-ok Testkanal (Mock)"), titles())
    }
}
