package ink.stroh.stfuok.adapter.ui.fx

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Labeled
import javafx.scene.control.TextInputControl
import java.nio.file.Path
import java.util.Collections
import java.util.Enumeration
import java.util.Locale
import java.util.ResourceBundle
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every FXML view loads with a test locale (spec/12): a pseudo-locale bundle marks each text as [[text]], so a text
 * that does not come from the bundle shows up unmarked. Views whose controllers need dependencies get fakes here.
 */
class ViewsInPseudoLocaleTest {
    private val base = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME).bundle
    private val pseudo = object : ResourceBundle() {
        override fun handleGetObject(key: String): Any = "[[${base.getString(key)}]]"
        override fun getKeys(): Enumeration<String> = Collections.enumeration(base.keySet())
    }
    private val views = FxmlViews(UiMessages(pseudo, Locale.forLanguageTag("en-XA"))) { type -> type.getDeclaredConstructor().newInstance() }
    private val names = Path.of("src/main/resources/ui").listDirectoryEntries("*.fxml").map { it.nameWithoutExtension }.sorted()

    private fun texts(node: Node): List<String> = listOfNotNull(
        (node as? Labeled)?.text,
        (node as? TextInputControl)?.promptText,
    ).filter { it.isNotEmpty() } + ((node as? Parent)?.childrenUnmodifiable?.flatMap { texts(it) } ?: emptyList())

    @Test
    fun everyViewLoadsWithOnlyBundleTexts() {
        val unmarked = FxThread.run { names.associateWith { name -> texts(views.load(name)).filterNot { it.startsWith("[[") } } }

        assertEquals(listOf("main"), names)
        assertTrue(unmarked.values.all { it.isEmpty() }, "texts not from the bundle: $unmarked")
    }
}
