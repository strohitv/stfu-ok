package ink.stroh.stfuok.adapter.persistence

class PostgresTemplateRepositoryIT : JdbcTemplateRepositoryContract() {
    override val vendor = PostgresVendor
}
