package ink.stroh.stfuok.adapter.persistence

class PostgresWatchPathRepositoryIT : JdbcWatchPathRepositoryContract() {
    override val vendor = PostgresVendor
}
