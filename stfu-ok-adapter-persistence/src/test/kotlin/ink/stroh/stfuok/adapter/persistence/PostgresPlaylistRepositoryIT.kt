package ink.stroh.stfuok.adapter.persistence

class PostgresPlaylistRepositoryIT : JdbcPlaylistRepositoryContract() {
    override val vendor = PostgresVendor
}
