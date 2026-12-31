package ink.stroh.stfuok.adapter.persistence

class PostgresArchiveRepositoryIT : JdbcArchiveRepositoryContract() {
    override val vendor = PostgresVendor
}
