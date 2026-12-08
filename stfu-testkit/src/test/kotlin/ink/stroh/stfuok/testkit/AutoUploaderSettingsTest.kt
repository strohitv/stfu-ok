package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class AutoUploaderSettingsTest {

    /** DEC Q30a. */
    @Test
    fun theDefaultsWaitFiveSecondsAndIgnorePartialDownloads() {
        val settings = AutoUploaderSettings()

        assertEquals(Duration.ofSeconds(5), settings.stabilityPeriod)
        assertEquals("*.part;*.tmp;*.crdownload", settings.ignoredFiles)
    }
}
