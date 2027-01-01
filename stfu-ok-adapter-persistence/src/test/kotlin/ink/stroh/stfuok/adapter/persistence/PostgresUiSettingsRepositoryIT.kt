package ink.stroh.stfuok.adapter.persistence

class PostgresUiSettingsRepositoryIT : JdbcUiSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
