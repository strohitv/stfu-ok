package ink.stroh.stfuok.adapter.persistence

class PostgresUpdaterSettingsRepositoryIT : JdbcUpdaterSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
