package ink.stroh.stfuok.adapter.persistence

class PostgresPlaylistServiceSettingsRepositoryIT : JdbcPlaylistServiceSettingsRepositoryContract() {
    override val vendor = PostgresVendor
}
