package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet

/** The linked channels in the service's database (PS3 P6), listed in the order they were added. */
class JdbcChannelRepository(database: Database) : ChannelRepository {

    private val jdbc = database.jdbc

    override fun add(title: String, youTubeChannelId: String): Channel {
        val keys = GeneratedKeyHolder()
        jdbc.sql("INSERT INTO channel (title, youtube_channel_id, needs_sign_in) VALUES (?, ?, FALSE)")
            .params(title, youTubeChannelId)
            .update(keys, "id")
        return Channel(ChannelId(keys.key!!.toLong()), title, youTubeChannelId)
    }

    override fun update(channel: Channel) {
        jdbc.sql("UPDATE channel SET title = ?, youtube_channel_id = ?, needs_sign_in = ? WHERE id = ?")
            .params(channel.title, channel.youTubeChannelId, channel.needsSignIn, channel.id.value)
            .update()
    }

    override fun find(id: ChannelId): Channel? =
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query(::channel).optional().orElse(null)

    override fun findByYouTubeChannelId(youTubeChannelId: String): Channel? =
        jdbc.sql("$SELECT WHERE youtube_channel_id = ?").param(youTubeChannelId).query(::channel).optional().orElse(null)

    override fun list(): List<Channel> = jdbc.sql("$SELECT ORDER BY id").query(::channel).list()

    override fun delete(id: ChannelId) {
        jdbc.sql("DELETE FROM channel WHERE id = ?").param(id.value).update()
    }

    private fun channel(row: ResultSet, @Suppress("UNUSED_PARAMETER") number: Int) = Channel(
        ChannelId(row.getLong("id")),
        row.getString("title"),
        row.getString("youtube_channel_id"),
        row.getBoolean("needs_sign_in"),
    )

    private companion object {
        const val SELECT = "SELECT id, title, youtube_channel_id, needs_sign_in FROM channel"
    }
}
