package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.ossecrets.OsPasswordEntries
import ink.stroh.stfuok.ossecrets.PasswordEntries
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore

/**
 * PS3 P8: the YouTube credentials in the secure storage of the operating system, one entry "channel/<id>" under
 * [service] ("stfu-ok-playlistservice").
 */
class OsTokenStore(private val entries: PasswordEntries, private val service: String) : TokenStore, AutoCloseable {

    @Synchronized
    override fun save(channel: ChannelId, credential: String) = entries.set(service, account(channel), credential)

    @Synchronized
    override fun load(channel: ChannelId): String? = entries.get(service, account(channel))

    @Synchronized
    override fun delete(channel: ChannelId) = entries.delete(service, account(channel))

    override fun close() {
        (entries as? AutoCloseable)?.close()
    }

    private fun account(channel: ChannelId) = "channel/${channel.value}"

    companion object {
        const val SERVICE = "stfu-ok-playlistservice"

        /** Opens the store of [osName] and probes it without writing (DEC Q91); throws SecretStoreException with the reason. */
        fun open(osName: String, service: String = SERVICE): OsTokenStore = OsTokenStore(OsPasswordEntries.open(osName, service), service)
    }
}
