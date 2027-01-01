package ink.stroh.stfuok.adapter.persistence

class PostgresAutoUploaderSettingsRepositoryIT : JdbcAutoUploaderSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
