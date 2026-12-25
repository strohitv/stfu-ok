package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PlaylistServiceConnectionService
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.PlaylistServiceConnectionView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q289, PS7b P2-P4: the connection to the playlist service, kept by the settings dialog. */
class PlaylistServiceConnectionServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val settings = InMemoryPlaylistServiceSettingsRepository()
    private val credentials = InMemoryCredentialStore()
    private val service = PlaylistServiceConnectionService(settings, credentials)

    @Test
    fun withoutSavedDataTheServiceIsOffAndPointsToThisComputerWithoutKeyOrCertificate() {
        assertEquals(UseCaseResult.Success(PlaylistServiceConnectionView(false, "localhost", null, false)), service.connection(caller))
    }
}
