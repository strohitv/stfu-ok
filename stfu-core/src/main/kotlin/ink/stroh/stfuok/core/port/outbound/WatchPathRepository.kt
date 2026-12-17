package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId

/** Outbound port: storage of watched directories, scoped by account. */
interface WatchPathRepository {
    /** Stores a new entry; the id of [path] is ignored and a new one is assigned. */
    fun add(path: WatchPath): WatchPath
    fun findByAccount(accountId: AccountId): List<WatchPath>

    /** Stores every setting of the entry with the id of [path] (DEC Q155) and returns it, or null for an unknown id. */
    fun update(path: WatchPath): WatchPath?

    /** Stores the last detected file of an entry (DEC Q159); an unknown id is ignored. [WatchPath.lastDetected] is only written here. */
    fun saveLastDetected(id: WatchPathId, detected: DetectedFile)

    /** Deletes one entry; false for an unknown id. */
    fun remove(id: WatchPathId): Boolean

    /** Deletes every entry of the account and returns them, in their order. */
    fun removeAll(accountId: AccountId): List<WatchPath>

    /** Exchanges the places of two entries in the stored order (DEC Q157); new entries go to the end. */
    fun swapOrder(first: WatchPathId, second: WatchPathId)
    fun find(id: WatchPathId): WatchPath?

    /** Every entry of every account, in the stored order (an AutoUploader run covers all accounts, DEC Q47k). */
    fun findAll(): List<WatchPath>
}
