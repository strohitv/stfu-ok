package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.core.domain.ReleaseNotes
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Neue Funktionen von STFU-OK" (old W12, SC14, DEC Q65, W3). Port calls on the core executor, properties on the JavaFX one. */
class ReleaseNotesModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val updates = FakeUpdatePort { where == "core" }
    private val model = ReleaseNotesModel(updates, messages, marking("core"), marking("fx"))
    private val shown = mutableListOf<String>()

    init {
        model.onShow = { shown += "$where ${model.notes.get()}" }
    }

    /** At start only with notes; on demand always, with a text when there are none (Markdown, DEC Q397: no HTML). */
    @Test
    fun theNotesShowAtStartOnlyWithNotesAndOnDemandAlways() {
        model.atStart()
        updates.notesAtStart = ReleaseNotes("# Neu", null)
        model.atStart()
        model.onDemand()

        assertEquals(listOf("fx # Neu", "fx Keine Versionshinweise vorhanden."), shown)
    }

    /** SC14: "Beim nächsten Start anzeigen" is the option showReleaseNotes; the pre-release choice stays. */
    @Test
    fun theCheckboxChangesTheOption() {
        updates.options = UpdaterOptions(showReleaseNotes = true, includePreReleases = true)
        updates.notes = ReleaseNotes("<p>Neu</p>", null)
        model.onDemand()
        val read = model.showAtStart.get()

        model.showAtStart.set(false)

        assertEquals(true, read)
        assertEquals("changeOptions false true", updates.calls.last())
    }
}
