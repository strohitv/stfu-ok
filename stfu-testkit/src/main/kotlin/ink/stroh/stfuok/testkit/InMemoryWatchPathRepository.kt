package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** In-memory fake of [WatchPathRepository]. */
class InMemoryWatchPathRepository : WatchPathRepository {
    private val paths = mutableListOf<WatchPath>()

    override fun add(path: WatchPath): WatchPath {
        paths += path
        return path
    }

    override fun findByAccount(accountId: AccountId): List<WatchPath> = paths.filter { it.accountId == accountId }
}
