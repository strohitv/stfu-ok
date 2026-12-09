package ink.stroh.stfuok.adapter.persistence

class PostgresQueueRepositoryIT : JdbcQueueRepositoryContract() {
    override val vendor = PostgresVendor
}
