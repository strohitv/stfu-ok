package ink.stroh.stfuok.adapter.desktop

import ink.stroh.stfuok.testkit.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC E1: which adapter shows the notifications, decided once at startup, with the reason in the log. */
class DesktopChoiceTest {

    private val log = RecordingLogger()
    private val bus = Result.success("session")
    private val noBus = Result.failure<String>(IllegalStateException("ServiceUnknown"))

    private fun choose(os: String, headless: Boolean = false, tray: Boolean = true, openBus: Result<String> = bus) =
        DesktopChoice.choose(os, headless, { tray }, { openBus }, log)

    @Test
    fun eachSystemGetsItsAdapter() {
        val choices = listOf(
            choose("Linux"),
            choose("Linux", openBus = noBus),
            choose("Windows 11"),
            choose("Mac OS X"),
            choose("Windows 11", tray = false),
            choose("Mac OS X", headless = true),
            choose("Linux", headless = true),
        )

        assertEquals(
            listOf(
                DesktopChoice.DBus("session"),
                DesktopChoice.None("no notification server on the session bus: ServiceUnknown"),
                DesktopChoice.Tray,
                DesktopChoice.Tray,
                DesktopChoice.None("the system tray is not supported"),
                DesktopChoice.None("headless JVM"),
                DesktopChoice.None("headless JVM"),
            ),
            choices,
        )
    }

    /** DEC E1: the choice and, without notifications, the reason are logged once. */
    @Test
    fun theChoiceIsLogged() {
        choose("Linux")
        choose("Windows 10")
        choose("Linux", headless = true)

        assertEquals(
            listOf(
                "INFO Desktop notifications through D-Bus (org.freedesktop.Notifications)",
                "INFO Desktop notifications from the system tray icon",
                "INFO Desktop notifications are off: headless JVM",
            ),
            log.entries,
        )
    }
}
