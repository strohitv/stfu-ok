package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 6, DEC Q52: the external playlist service is only a placeholder in version 1. */
class PlaylistServiceSettingsTest {

    @Test
    fun theServiceIsOffAndUnconfiguredByDefault() {
        assertEquals(PlaylistServiceSettings(enabled = false, host = "", port = null, user = ""), PlaylistServiceSettings())
    }
}
