package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Prozesse wählen" (old W10, DEC Q212). */
class ProcessesModelTest {
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val runs = RecordingRunControl { where == "core" }
    private val model = ProcessesModel(runs, marking("core"), marking("fx"))

    private fun rows() = model.rows.map { "${it.name} | ${it.description} | ${it.chosen.get()}" }

    /** Name and Beschreibung in the core's order; the chosen processes that still run are ticked. */
    @Test
    fun openingListsTheProgramsWithTheChosenOnesTicked() {
        runs.running += ProcessInfo(8, "obs", "OBS Studio")
        runs.running += ProcessInfo(9, "vlc", "VLC")
        val opened = mutableListOf<String>()
        model.onOpen = { opened += where }

        model.open(setOf(8L, 5L))

        assertEquals(listOf("obs | OBS Studio | true", "vlc | VLC | false"), rows())
        assertEquals(listOf("fx"), opened)
        assertEquals(setOf(8L), model.chosen())
    }

    /** "Aktualisieren" reads again and keeps the ticks of the programs that still run. */
    @Test
    fun refreshingKeepsTheTicks() {
        runs.running += ProcessInfo(8, "obs", "OBS Studio")
        runs.running += ProcessInfo(9, "vlc", "VLC")
        model.open(emptySet())
        model.rows[1].chosen.set(true)
        runs.running.removeAt(0)
        runs.running += ProcessInfo(10, "zoom", "Zoom")

        model.refresh()

        assertEquals(listOf("vlc | VLC | true", "zoom | Zoom | false"), rows())
        assertEquals(listOf("programs", "programs"), runs.calls)
    }
}
