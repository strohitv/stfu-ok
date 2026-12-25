package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.domain.ConnectionFailure
import ink.stroh.stfuok.core.domain.ConnectionTestResult
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionPort
import ink.stroh.stfuok.core.port.inbound.EditPlaylistServiceConnection
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceClientSettings
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionCheck
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** DEC Q289, PS7b P2-P4: the connection to the playlist service, kept by the settings dialog. */
class PlaylistServiceConnectionServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val settings = InMemoryPlaylistServiceSettingsRepository()
    private val credentials = InMemoryCredentialStore()
    private val connector = FakePlaylistServiceConnector()
    private val service = PlaylistServiceConnectionService(settings, credentials, connector)

    @Test
    fun withoutSavedDataTheServiceIsOffAndPointsToThisComputerWithoutKeyOrCertificate() {
        assertEquals(UseCaseResult.Success(PlaylistServiceConnectionView(false, "localhost", null, false)), service.connection(caller))
    }

    @Test
    fun savingStoresTheSettingsAndTheKeyButTheViewNeverHoldsTheKey() {
        val saved = service.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", "AB:CD", "key-1"))

        val expected = PlaylistServiceConnectionView(true, "playlists.example.org", "AB:CD", true)
        assertEquals(UseCaseResult.Success(expected), saved)
        assertEquals(UseCaseResult.Success(expected), service.connection(caller))
        assertEquals(PlaylistServiceSettings(true, "playlists.example.org", "AB:CD"), settings.load())
        assertEquals("key-1", credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
        assertEquals(false, "key-1" in EditPlaylistServiceConnection(true, "a", null, "key-1").toString())
    }

    @Test
    fun withoutAKeyTheStoredOneStaysAndANewOneReplacesIt() {
        service.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", null, "key-1"))

        service.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", null, null))
        val kept = credentials.load(PlaylistServiceConnectionService.ACCESS_KEY)
        service.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", null, "key-2"))

        assertEquals("key-1", kept)
        assertEquals("key-2", credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
    }

    private fun invalid(field: String) = UseCaseResult.Failure(UseCaseError(ErrorCode.INVALID_SETTING, listOf(field)))

    @Test
    fun switchedOnWithABlankAddressIsRefusedAndNothingIsStored() {
        val saved = service.saveConnection(caller, EditPlaylistServiceConnection(true, "  ", null, "key-1"))

        assertEquals(invalid("playlistService.address"), saved)
        assertEquals(PlaylistServiceSettings(), settings.load())
        assertEquals(null, credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
    }

    @Test
    fun switchedOnWithAnAddressTheConnectorRefusesIsRefused() {
        val saved = service.saveConnection(caller, EditPlaylistServiceConnection(true, "http://playlists.example.org", null, "key-1"))

        assertEquals(invalid("playlistService.address"), saved)
        assertEquals(PlaylistServiceSettings(), settings.load())
    }

    @Test
    fun switchedOnWithoutAStoredOrGivenKeyIsRefused() {
        val saved = service.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", null, null))

        assertEquals(invalid("playlistService.accessKey"), saved)
        assertEquals(PlaylistServiceSettings(), settings.load())
    }

    @Test
    fun switchedOffAnyAddressIsStoredWithoutAKeyOrACheck() {
        val saved = service.saveConnection(caller, EditPlaylistServiceConnection(false, "http://old", null, null))

        assertEquals(UseCaseResult.Success(PlaylistServiceConnectionView(false, "http://old", null, false)), saved)
    }

    private val lockedStore = object : CredentialStore by credentials {
        override fun save(key: CredentialKey, secret: String) = throw CredentialStoreException("the keyring is locked")
    }

    @Test
    fun aFailingCredentialStoreIsReportedAndTheSettingsAreNotStored() {
        val locked = PlaylistServiceConnectionService(settings, lockedStore, connector)

        val saved = locked.saveConnection(caller, EditPlaylistServiceConnection(true, "playlists.example.org", null, "key-1"))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.CREDENTIAL_STORE_FAILED, listOf("the keyring is locked"))), saved)
        assertEquals(PlaylistServiceSettings(), settings.load())
    }

    @Test
    fun aTestPassesAddressKeyAndCertificateToTheConnectorAndAnswersWithItsResult() {
        connector.next = ConnectionTestResult.UnknownCertificate("AB:CD", "CN=playlists")

        val tested = service.testConnection(caller, PlaylistServiceConnectionCheck("playlists.example.org", "EF:01", "key-9"))

        assertEquals(UseCaseResult.Success(ConnectionTestResult.UnknownCertificate("AB:CD", "CN=playlists")), tested)
        assertEquals(listOf("playlists.example.org", "key-9", "EF:01"), connector.lastTest)
    }

    @Test
    fun aTestWithoutAKeyUsesTheStoredOneAndWithoutAnyIsRefused() {
        val refused = service.testConnection(caller, PlaylistServiceConnectionCheck("playlists.example.org", null, null))
        credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, "stored-key")
        connector.next = ConnectionTestResult.Failed(ConnectionFailure.UNREACHABLE)

        service.testConnection(caller, PlaylistServiceConnectionCheck("playlists.example.org", null, null))

        assertEquals(invalid("playlistService.accessKey"), refused)
        assertEquals(listOf("playlists.example.org", "stored-key", null), connector.lastTest)
    }

    @Test
    fun aRenewedKeyReplacesTheStoredOneAndAFailingStoreIsReported() {
        credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, "old-key")

        val stored = service.storeRenewedKey(caller, "new-key")
        val refused = PlaylistServiceConnectionService(settings, lockedStore, connector).storeRenewedKey(caller, "newer-key")

        assertEquals(UseCaseResult.Success(Unit), stored)
        assertEquals("new-key", credentials.load(PlaylistServiceConnectionService.ACCESS_KEY))
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.CREDENTIAL_STORE_FAILED, listOf("the keyring is locked"))), refused)
    }

    @Test
    fun theWindowGetsTheStoredConnectionOnlyWhenItIsSetUp() {
        fun clientSettings() = (service.clientSettings(caller) as UseCaseResult.Success).value
        val off = clientSettings()
        settings.save(PlaylistServiceSettings(true, " ", null))
        credentials.save(PlaylistServiceConnectionService.ACCESS_KEY, "key-1")
        val blank = clientSettings()
        settings.save(PlaylistServiceSettings(true, "playlists.example.org", "AB:CD"))
        val ready = assertIs<PlaylistServiceClientSettings.Ready>(clientSettings())
        credentials.delete(PlaylistServiceConnectionService.ACCESS_KEY)

        assertEquals(listOf(PlaylistServiceClientSettings.NotSetUp, PlaylistServiceClientSettings.NotSetUp), listOf(off, blank))
        assertEquals(listOf("playlists.example.org", "key-1", "AB:CD"), listOf(ready.address, ready.accessKey, ready.trustedFingerprint))
        assertEquals(false, "key-1" in ready.toString())
        assertEquals(PlaylistServiceClientSettings.NotSetUp, clientSettings())
    }

    @Test
    fun aReaderMayReadTheConnectionButNotChangeTestOrUseIt() {
        val port = PermissionEnforcement.protect(PlaylistServiceConnectionPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val denied = UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION")))

        assertIs<UseCaseResult.Success<*>>(port.connection(reader))
        assertEquals(denied, port.saveConnection(reader, EditPlaylistServiceConnection(false, "localhost", null, null)))
        assertEquals(denied, port.testConnection(reader, PlaylistServiceConnectionCheck("localhost", null, "key")))
        assertEquals(denied, port.storeRenewedKey(reader, "key"))
        assertEquals(denied, port.clientSettings(reader))
    }
}
