package ink.stroh.stfuok.adapter.persistence

class PostgresEndActionSettingsRepositoryIT : JdbcEndActionSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
