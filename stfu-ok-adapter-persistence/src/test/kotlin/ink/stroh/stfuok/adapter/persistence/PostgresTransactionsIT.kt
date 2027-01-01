package ink.stroh.stfuok.adapter.persistence

class PostgresTransactionsIT : JdbcTransactionsContract() {
    override val vendor = PostgresVendor
}
