package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.port.outbound.TransactionPort

/** [TransactionPort] on the database's transactions (DEC Q71); repositories on the same data source join them. */
class JdbcTransactions(private val database: Database) : TransactionPort {
    override fun <T> inTransaction(block: () -> T): T = database.inTransaction(block)
}
