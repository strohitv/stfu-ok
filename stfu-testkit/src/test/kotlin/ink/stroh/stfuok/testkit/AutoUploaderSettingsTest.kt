package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AutoUploaderSettingsTest {

    /** DEC Q30a. */
    @Test
    fun theDefaultsWaitFiveSecondsAndIgnorePartialDownloads() {
        val settings = AutoUploaderSettings()

        assertEquals(Duration.ofSeconds(5), settings.stabilityPeriod)
        assertEquals("*.part;*.tmp;*.crdownload", settings.ignoredFiles)
    }

    @Test
    fun aStabilityPeriodBelowOneSecondIsRefused() {
        assertFailsWith<IllegalArgumentException> { AutoUploaderSettings(stabilityPeriod = Duration.ofMillis(999)) }
        AutoUploaderSettings(stabilityPeriod = Duration.ofSeconds(1))
    }

    /** DEC Q31b. */
    @Test
    fun pollingRunsEveryTenSecondsByDefaultAndNotMoreOftenThanEveryTwo() {
        assertEquals(Duration.ofSeconds(10), AutoUploaderSettings().pollingInterval)
        assertFailsWith<IllegalArgumentException> { AutoUploaderSettings(pollingInterval = Duration.ofMillis(1999)) }
        AutoUploaderSettings(pollingInterval = Duration.ofSeconds(2))
    }

    /** DEC Q31b: null turns the safety rescan off. */
    @Test
    fun theSafetyRescanRunsEveryTenMinutesByDefaultNotMoreOftenThanEveryMinuteAndCanBeOff() {
        assertEquals(Duration.ofMinutes(10), AutoUploaderSettings().safetyRescanInterval)
        assertFailsWith<IllegalArgumentException> { AutoUploaderSettings(safetyRescanInterval = Duration.ofSeconds(59)) }
        AutoUploaderSettings(safetyRescanInterval = Duration.ofMinutes(1))
        AutoUploaderSettings(safetyRescanInterval = null)
    }

    /** DEC Q16 and Q31b: application properties for now. */
    @Test
    fun threeMissesWithinAnHourSwitchADirectoryToPollingByDefault() {
        val settings = AutoUploaderSettings()

        assertEquals(listOf<Any>(3, Duration.ofHours(1)), listOf(settings.missesForPolling, settings.missWindow))
    }
}
