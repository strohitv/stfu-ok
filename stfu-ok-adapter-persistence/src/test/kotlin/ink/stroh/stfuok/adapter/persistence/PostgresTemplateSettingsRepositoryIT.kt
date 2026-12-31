package ink.stroh.stfuok.adapter.persistence

class PostgresTemplateSettingsRepositoryIT : JdbcTemplateSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
