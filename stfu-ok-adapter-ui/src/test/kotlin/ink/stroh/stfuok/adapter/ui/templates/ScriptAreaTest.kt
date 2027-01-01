package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.beans.property.SimpleStringProperty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** The script editor (DEC QL16, Q172): a RichTextFX CodeArea with line numbers and Kotlin highlighting, synced with a text. */
class ScriptAreaTest {
    @Test
    fun theAreaShowsTheTextHighlightedAndSyncsBothWays() {
        val text = SimpleStringProperty("val x = 1")

        val shown = FxThread.run {
            val area = ScriptArea().apply { bind(text) }
            val first = listOf(area.text, area.getStyleOfChar(0).joinToString(), area.getStyleOfChar(8).joinToString())
            area.replaceText("fun f() {}")
            val typed = text.get()
            text.set("// neu")
            listOf(first, listOf(typed, area.text, area.getStyleOfChar(0).joinToString()), listOf(area.paragraphGraphicFactory))
        }

        assertEquals(listOf("val x = 1", "keyword", "number"), shown[0])
        assertEquals(listOf("fun f() {}", "// neu", "comment"), shown[1])
        assertNotNull(shown[2].single())
    }
}
