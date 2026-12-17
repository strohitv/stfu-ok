package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** In-memory fake of [WatchPathRepository]. */
class InMemoryWatchPathRepository : WatchPathRepository {
    private val paths = mutableListOf<WatchPath>()
    private var lastId = 0L

    override fun add(path: WatchPath): WatchPath {
        val stored = path.copy(id = WatchPathId(++lastId))
        paths += stored
        return stored
    }

    override fun findByAccount(accountId: AccountId): List<WatchPath> = paths.filter { it.accountId == accountId }

    override fun update(path: WatchPath): WatchPath? {
        val index = paths.indexOfFirst { it.id == path.id }.takeIf { it >= 0 } ?: return null
        paths[index] = path.copy(accountId = paths[index].accountId, lastDetected = paths[index].lastDetected)
        return paths[index]
    }

    override fun saveLastDetected(id: WatchPathId, detected: DetectedFile) {
        paths.replaceAll { if (it.id == id) it.copy(lastDetected = detected) else it }
    }

    override fun remove(id: WatchPathId): Boolean = paths.removeIf { it.id == id }

    override fun removeAll(accountId: AccountId): List<WatchPath> = findByAccount(accountId).also { paths.removeAll(it) }

    override fun swapOrder(first: WatchPathId, second: WatchPathId) {
        val a = paths.indexOfFirst { it.id == first }
        val b = paths.indexOfFirst { it.id == second }
        if (a >= 0 && b >= 0) paths[a] = paths[b].also { paths[b] = paths[a] }
    }

    override fun find(id: WatchPathId): WatchPath? = paths.find { it.id == id }

    override fun findAll(): List<WatchPath> = paths.toList()
}
