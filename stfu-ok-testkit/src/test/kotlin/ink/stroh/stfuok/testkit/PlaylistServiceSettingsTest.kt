package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q289, PS7b P1: the playlist service is off and points to this computer by default. */
class PlaylistServiceSettingsTest {

    @Test
    fun theServiceIsOffAndPointsToThisComputerByDefault() {
        assertEquals(PlaylistServiceSettings(enabled = false, address = "localhost", trustedFingerprint = null), PlaylistServiceSettings())
    }
}
