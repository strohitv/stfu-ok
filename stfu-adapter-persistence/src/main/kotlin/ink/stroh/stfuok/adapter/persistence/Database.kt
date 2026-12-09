package ink.stroh.stfuok.adapter.persistence

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import javax.sql.DataSource

/** The SQL access of the repositories (DEC Q67): JdbcClient, and transactions that nested calls join (Q71). */
class Database(dataSource: DataSource) {
    val jdbc: JdbcClient = JdbcClient.create(dataSource)
    private val transactions = TransactionTemplate(DataSourceTransactionManager(dataSource))

    fun <T> inTransaction(block: () -> T): T = transactions.execute { block() } as T
}
