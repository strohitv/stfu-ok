package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** CS6 P5, P6: one message per requirement, with a sign in front, what is missing, what to do and what it means. */
class LegacyCSharpTextsTest {

    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val until = "Bis dahin bleiben alle <<< >>>-Blöcke dieses Templates leer."
    private val notAvailable = "Legacy C# Support ist nicht verfügbar:"

    @Test
    fun eachMissingRequirementHasItsMessage() {
        val texts = LegacyCSharpRequirement.entries.map { LegacyCSharpTexts.message(LegacyCSharpCheck.Missing(it, "D"), messages) }

        assertEquals(
            listOf(
                "⚠ Legacy C# Support gibt es nur unter Windows. $until",
                "⚠ $notAvailable Der Ordner der alten STFU-Installation ist nicht gesetzt oder existiert nicht (D). " +
                    "Wähle ihn in den Einstellungen unter „Legacy C# Support“. $until",
                "⚠ $notAvailable In diesem Ordner fehlt STFU.AutoUploader.exe. Wähle den Ordner, in dem die alte STFU-Installation liegt. $until",
                "⚠ $notAvailable Im Ordner lib der alten STFU-Installation fehlen Roslyn-Dateien oder sie haben eine andere Version (D). " +
                    "Stelle die alte STFU-Installation wieder her. $until",
                "⚠ $notAvailable STFU.Lib.Youtube.Automation.dll im Ordner lib fehlt oder hat keine Standardfunktionen (D). " +
                    "Stelle die alte STFU-Installation wieder her. $until",
                "⚠ $notAvailable .NET Framework 4.8 fehlt oder der C#-Host startet nicht (D). Installiere .NET Framework 4.8 von Microsoft. $until",
            ),
            texts,
        )
    }

    @Test
    fun metRequirementsHaveNoMessage() {
        assertEquals("", LegacyCSharpTexts.message(LegacyCSharpCheck.Met, messages))
    }
}
