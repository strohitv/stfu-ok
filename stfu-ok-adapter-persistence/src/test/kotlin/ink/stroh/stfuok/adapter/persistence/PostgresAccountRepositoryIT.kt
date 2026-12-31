package ink.stroh.stfuok.adapter.persistence

class PostgresAccountRepositoryIT : JdbcAccountRepositoryContract() {
    override val vendor = PostgresVendor
}
