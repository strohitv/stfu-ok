package ink.stroh.stfuok.adapter.ui.i18n

import ink.stroh.stfuok.core.application.CredentialStoreService
import ink.stroh.stfuok.core.port.inbound.Message
import kotlin.test.Test
import kotlin.test.assertEquals

/** German texts of core messages in the UI bundle (DEC Q135); moved here with the text from the credential adapter. */
class CoreMessageTextsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)

    /** DEC Q91: the German notice of a fallback run, with the reason. */
    @Test
    fun theCredentialFallbackNoticeNamesTheReason() {
        val text = messages.text(Message(CredentialStoreService.FILE_FALLBACK_NOTICE, listOf("kein Schlüsselbund")))

        assertEquals(
            "Der sichere Speicher des Betriebssystems ist nicht verfügbar (kein Schlüsselbund). " +
                "Zugangsdaten werden deshalb in einer verschlüsselten Datei gespeichert, die an diesen Rechner und " +
                "diesen Benutzer gebunden ist. Sie ist schwächer geschützt als der Speicher des Betriebssystems.",
            text,
        )
    }
}
