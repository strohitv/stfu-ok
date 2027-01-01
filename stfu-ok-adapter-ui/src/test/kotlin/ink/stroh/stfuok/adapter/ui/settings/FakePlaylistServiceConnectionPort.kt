package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditPlaylistServiceConnection
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionCheck
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.testkit.FakePlaylistServiceConnector
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.InMemoryPlaylistServiceSettingsRepository

/** The real use case on fakes; records the calls and whether they ran on the core executor ([onCore]). */
class FakePlaylistServiceConnectionPort(private val onCore: () -> Boolean = { true }) : PlaylistServiceConnectionPort {
    val settings = InMemoryPlaylistServiceSettingsRepository()
    val credentials = InMemoryCredentialStore()
    val connector = FakePlaylistServiceConnector()
    /** While true, the credential store refuses to save. */
    var storeRefuses = false
    private val store = object : CredentialStore by credentials {
        override fun save(key: CredentialKey, secret: String) =
            if (storeRefuses) throw CredentialStoreException("the keyring is locked") else credentials.save(key, secret)
    }
    private val service = PlaylistServiceConnectionService(settings, store, connector)
    val calls = mutableListOf<String>()

    private fun <T> record(name: String, call: () -> T): T {
        calls += name + if (onCore()) "" else " off core"
        return call()
    }

    override fun connection(caller: CallerContext): UseCaseResult<PlaylistServiceConnectionView> = record("connection") { service.connection(caller) }

    override fun saveConnection(caller: CallerContext, edit: EditPlaylistServiceConnection) = record("saveConnection") { service.saveConnection(caller, edit) }

    override fun testConnection(caller: CallerContext, check: PlaylistServiceConnectionCheck): UseCaseResult<ConnectionTestResult> =
        record("testConnection") { service.testConnection(caller, check) }

    override fun storeRenewedKey(caller: CallerContext, accessKey: String) = record("storeRenewedKey") { service.storeRenewedKey(caller, accessKey) }

    override fun clientSettings(caller: CallerContext): UseCaseResult<PlaylistServiceClientSettings> = record("clientSettings") { service.clientSettings(caller) }
}
