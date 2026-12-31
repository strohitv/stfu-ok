package ink.stroh.stfuok.adapter.persistence

class PostgresLegacyCSharpSettingsRepositoryIT : JdbcLegacyCSharpSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
