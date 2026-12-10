package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.application.CredentialStoreService
import org.junit.jupiter.api.Test
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle
import kotlin.test.assertEquals

/** DEC Q91: the German notice of a fallback run, with the reason, for the UI (F). */
class CredentialTextsTest {

    @Test
    fun theFallbackNoticeNamesTheReason() {
        val bundle = ResourceBundle.getBundle("i18n.credentials", Locale.GERMAN)

        val text = MessageFormat(bundle.getString(CredentialStoreService.FILE_FALLBACK_NOTICE), Locale.GERMAN).format(arrayOf("kein Schlüsselbund"))

        assertEquals(
            "Der sichere Speicher des Betriebssystems ist nicht verfügbar (kein Schlüsselbund). " +
                "Zugangsdaten werden deshalb in einer verschlüsselten Datei gespeichert, die an diesen Rechner und " +
                "diesen Benutzer gebunden ist. Sie ist schwächer geschützt als der Speicher des Betriebssystems.",
            text,
        )
    }
}
