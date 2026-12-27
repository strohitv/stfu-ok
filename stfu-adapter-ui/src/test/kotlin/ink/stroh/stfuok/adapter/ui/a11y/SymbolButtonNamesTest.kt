package ink.stroh.stfuok.adapter.ui.a11y

import java.nio.file.Path
import java.util.Locale
import java.util.ResourceBundle
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC3 test 5, P3: every button that shows only a symbol says what it does, in German and in English. */
class SymbolButtonNamesTest {
    // The base bundle is German; asking for Locale.GERMAN would fall back to the machine's locale.
    private val german = ResourceBundle.getBundle("i18n/messages", Locale.ROOT)
    private val english = ResourceBundle.getBundle("i18n/messages", Locale.ENGLISH)

    /** The spoken name of the button [id] in [view] (src/main/resources/ui), in [bundle]. */
    private fun name(view: String, id: String, bundle: ResourceBundle): String {
        val fxml = Path.of("src/main/resources/ui/$view.fxml").readText()
        val key = Regex("""fx:id="$id" accessibleText="%([^"]+)"""").find(fxml)?.groupValues?.get(1) ?: return "no name"
        return bundle.getString(key)
    }

    private val buttons = listOf(
        Triple("add-videos", "addButton", "Videos hinzufügen / Add videos"),
        Triple("add-videos", "upButton", "Nach oben schieben / Move up"),
        Triple("add-videos", "downButton", "Nach unten schieben / Move down"),
        Triple("add-videos", "removeButton", "Ausgewählte Videos entfernen / Remove selected videos"),
        Triple("run-control", "addVideosButton", "Videos hinzufügen / Add videos"),
        Triple("run-control", "programsButton", "Programme wählen, auf die gewartet wird / Choose programs to wait for"),
        Triple("paths-dialog", "addButton", "Pfad hinzufügen / Add path"),
        Triple("paths-dialog", "removeButton", "Markierten Pfad löschen / Delete selected path"),
        Triple("settings", "chooseScriptButton", "Skript wählen / Choose script"),
        Triple("components/video-details-editor", "chooseThumbnail", "Thumbnail wählen / Choose thumbnail"),
        Triple("templates", "addButton", "Template hinzufügen / Add template"),
        Triple("templates", "removeButton", "Markiertes Template in den Papierkorb / Move selected template to the bin"),
        Triple("templates", "duplicateButton", "Markiertes Template kopieren / Copy selected template"),
        Triple("templates", "slotUpButton", "Zeitslot nach oben schieben / Move time slot up"),
        Triple("templates", "slotDownButton", "Zeitslot nach unten schieben / Move time slot down"),
        Triple("templates", "plusDayButton", "Einen Tag mehr überspringen / Skip one day more"),
        Triple("templates", "minusDayButton", "Einen Tag weniger überspringen / Skip one day less"),
        Triple("templates", "plusWeekButton", "Eine Woche mehr überspringen / Skip one week more"),
        Triple("templates", "minusWeekButton", "Eine Woche weniger überspringen / Skip one week less"),
        Triple("templates", "removeSlotsButton", "Markierte Zeitslots löschen / Delete selected time slots"),
        Triple("templates", "addPlannedButton", "Geplantes Video hinzufügen / Add planned video"),
        Triple("templates", "removePlannedButton", "Markiertes geplantes Video entfernen / Remove selected planned video"),
    )

    @Test
    fun eachSymbolButtonSaysWhatItDoes() {
        assertEquals(
            buttons.map { (view, id, names) -> "$view $id: $names" },
            buttons.map { (view, id, _) -> "$view $id: ${name(view, id, german)} / ${name(view, id, english)}" },
        )
    }
}
