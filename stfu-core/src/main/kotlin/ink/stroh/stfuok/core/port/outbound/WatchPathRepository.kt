package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId

/** Outbound port: storage of watched directories, scoped by account. */
interface WatchPathRepository {
    /** Stores a new entry; the id of [path] is ignored and a new one is assigned. */
    fun add(path: WatchPath): WatchPath
    fun findByAccount(accountId: AccountId): List<WatchPath>
    fun find(id: WatchPathId): WatchPath?

    /** Every entry of every account, in insertion order (an AutoUploader run covers all accounts, DEC Q47k). */
    fun findAll(): List<WatchPath>
}
