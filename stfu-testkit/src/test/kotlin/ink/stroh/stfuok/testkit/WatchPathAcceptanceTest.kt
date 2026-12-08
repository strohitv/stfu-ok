package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import kotlin.test.Test
import kotlin.test.assertEquals

/** Acceptance test of the walking skeleton: an inbound port driven with an in-memory outbound adapter. */
class WatchPathAcceptanceTest {

    private val accountA = AccountId("account-a")
    private val port: WatchPathPort = WatchPathService(InMemoryWatchPathRepository())

    @Test
    fun addedWatchDirectoryIsListedForItsAccount() {
        val added = port.add(AddWatchPath(accountA, "/videos/lets-play", TemplateId(1)))

        val expected = WatchPathView(
            id = added.id,
            accountId = accountA,
            directory = "/videos/lets-play",
            templateId = TemplateId(1),
            filterPatterns = "*.mp4;*.mkv",
            recursive = false,
            includeHidden = false,
            inactive = false,
            searchOrder = SearchOrder.NAME_ASCENDING,
            moveAfterUpload = false,
        )
        assertEquals(listOf(expected), port.list(accountA))
    }
}
