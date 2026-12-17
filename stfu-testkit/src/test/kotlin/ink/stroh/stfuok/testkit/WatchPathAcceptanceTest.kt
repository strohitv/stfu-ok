package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import kotlin.test.Test
import kotlin.test.assertEquals

/** Acceptance test of the walking skeleton: an inbound port driven with an in-memory outbound adapter. */
class WatchPathAcceptanceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val events = EventBus(MutableClock())
    private val accountA = TestAccounts.A.id
    private val port: WatchPathPort = WatchPathService(
        InMemoryWatchPathRepository(), events, PathRules.LINUX, InMemoryTemplateRepository(Template(TemplateId(1), TestAccounts.A.id)),
    )

    @Test
    fun addedWatchDirectoryIsListedForItsAccount() {
        val added = port.add(caller, AddWatchPath(accountA, "/videos/lets-play", TemplateId(1))).orFail()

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
        assertEquals(listOf(expected), port.list(caller, accountA).orFail())
    }
}
