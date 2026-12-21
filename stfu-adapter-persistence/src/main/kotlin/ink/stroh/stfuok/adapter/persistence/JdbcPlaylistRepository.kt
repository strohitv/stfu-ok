package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import java.time.Instant

/** [PlaylistRepository] on youtube_playlist; a refresh replaces an account's list in one transaction. */
class JdbcPlaylistRepository(private val database: Database) : PlaylistRepository {
    private val jdbc = database.jdbc

    override fun findByAccount(accountId: AccountId): List<Playlist> =
        jdbc.sql("SELECT playlist_id, title, published_at FROM youtube_playlist WHERE account_id = ? ORDER BY position")
            .param(accountId.value)
            .query { rs, _ ->
                Playlist(rs.getString("playlist_id"), rs.getString("title"), rs.getLong("published_at").takeUnless { rs.wasNull() }?.let(Instant::ofEpochMilli))
            }
            .list()

    override fun replace(accountId: AccountId, playlists: List<Playlist>) {
        database.inTransaction {
            jdbc.sql("DELETE FROM youtube_playlist WHERE account_id = ?").param(accountId.value).update()
            playlists.forEachIndexed { position, playlist ->
                jdbc.sql("INSERT INTO youtube_playlist (account_id, playlist_id, position, title, published_at) VALUES (?, ?, ?, ?, ?)")
                    .params(listOf(accountId.value, playlist.id, position, playlist.title, playlist.publishedAt?.toEpochMilli()))
                    .update()
            }
        }
    }
}
