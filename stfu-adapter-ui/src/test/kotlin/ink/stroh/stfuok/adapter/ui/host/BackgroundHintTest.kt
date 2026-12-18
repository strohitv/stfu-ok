package ink.stroh.stfuok.adapter.ui.host

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q231, Z1: the first time the window is closed the app says it goes on; never again, also after a restart. */
class BackgroundHintTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theHintShowsOnlyTheFirstTime() {
        var shown = 0
        val marker = folder.resolve("background-hint-shown")

        BackgroundHint(marker) { shown++ }.windowHidden()
        BackgroundHint(marker) { shown++ }.windowHidden()

        assertEquals(1, shown)
    }
}
