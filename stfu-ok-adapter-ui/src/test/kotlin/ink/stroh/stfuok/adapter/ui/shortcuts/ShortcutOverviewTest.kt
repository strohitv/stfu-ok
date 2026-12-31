package ink.stroh.stfuok.adapter.ui.shortcuts

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** KB3 test 44, DEC Q344 a: the overview's list and the views agree, so the overview cannot drift from the windows. */
class ShortcutOverviewTest {
    /** The keys a view writes: per button or menu entry its keys and its name (menu entry text, else tooltip, else text). */
    private fun written(view: String): Set<Pair<String, String>> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ShortcutOverviewTest::class.java.getResourceAsStream("/ui/$view")!!)
        val all = document.getElementsByTagName("*").let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
        fun children(element: Element, tag: String) = all.filter { it.parentNode === element && it.tagName == tag }
        fun key(text: String) = text.removePrefix("%")
        val menuNames = all.filter { it.tagName == "MenuItem" }.mapNotNull { item ->
            children(item, "properties").firstOrNull()?.getAttribute("fires")?.takeIf { it.isNotEmpty() }?.let { it to key(item.getAttribute("text")) }
        }.toMap()
        return all.filter { it.tagName in setOf("Button", "MenuItem", "MenuButton") }.mapNotNull { element ->
            val properties = children(element, "properties").firstOrNull()
            val fires = properties?.getAttribute("fires").orEmpty().isNotEmpty()
            val keys = listOfNotNull(
                "Enter".takeIf { element.getAttribute("defaultButton") == "true" },
                "Esc".takeIf { element.getAttribute("cancelButton") == "true" },
                element.getAttribute("accelerator").takeIf { it.isNotEmpty() && !fires },
            ) + properties?.getAttribute("shortcut").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() && !fires }
            val tooltip = children(element, "tooltip").firstOrNull()?.let { children(it, "Tooltip").firstOrNull() }?.getAttribute("text")
            val name = menuNames[element.getAttribute("fx:id")] ?: tooltip?.let(::key) ?: key(element.getAttribute("text"))
            if (keys.isEmpty()) null else keys.joinToString(", ") to name
        }.toSet()
    }

    @Test
    fun theListHasExactlyTheKeysTheViewsWrite() {
        val windows = ShortcutOverview.load()
        val differences = windows.filter { it.views.isNotEmpty() }.mapNotNull { window ->
            val listed = window.entries.filterNot { it.code }.map { it.keys.joinToString(", ") to it.textKey }.toSet()
            val inViews = window.views.flatMap(::written).toSet()
            if (listed == inViews) null else "${window.titleKey}: missing ${inViews - listed}, not in the views ${listed - inViews}"
        }

        assertEquals(emptyList(), differences)
        assertTrue(windows.size >= 18, "every window is listed: ${windows.map { it.titleKey }}")
    }
}
