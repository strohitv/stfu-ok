package ink.stroh.stfuok.adapter.ui.fx

import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.control.Label
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/** FXML views get their texts from the bundle and their controllers from the injected factory (spec/04). */
class FxmlViewsTest {
    private val created = mutableListOf<SampleController>()
    private val views = FxmlViews(UiMessages.load(UiLanguage("en"), "i18n/sample"), root = "/test-ui/") { type ->
        assertEquals(SampleController::class.java, type)
        SampleController("factory").also { created += it }
    }

    @Test
    fun aViewGetsItsTextsFromTheBundleAndItsControllerFromTheFactory() {
        val label = FxThread.run { views.load("sample").childrenUnmodifiable.single() as Label }

        assertEquals("Hello", label.text)
        assertSame(label, created.single().greeting)
    }

    @Test
    fun aViewIsLoadedOnlyOnTheJavaFxThread() {
        FxThread.run { }

        assertFailsWith<IllegalStateException> { views.load("sample") }
        assertEquals(emptyList(), created)
    }
}
