package ink.stroh.stfuok.adapter.ui.keys

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.TabPane
import javafx.scene.input.KeyCode
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB3 part A: the keys of a window, written in its FXML (P2, P3). */
class WindowKeysTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val views = FxmlViews(messages, "/test-ui/") { error("no controller") }
    private val fired = mutableListOf<String>()

    /** The test window in a scene with its skins and WindowKeys; every button records when it fires. */
    private fun window(): Parent {
        val root = views.load("window-keys")
        val scene = Scene(root)
        root.applyCss()
        root.lookupAll(".button").filterIsInstance<Button>().forEach { button -> button.setOnAction { fired += button.id } }
        WindowKeys.install(scene, messages.bundle, "Linux")
        return root
    }

    private fun Parent.button(id: String) = lookup("#$id") as Button

    /** Test 1: a button fires on its key while it is enabled and shown. */
    @Test
    fun aButtonFiresOnItsKeyWhileEnabledAndShown() {
        FxThread.run {
            val root = window()
            Keys.press(root, KeyCode.S, shortcut = true)
            root.button("save").isDisable = true
            Keys.press(root, KeyCode.S, shortcut = true)
            Keys.press(root, KeyCode.O, shortcut = true)
            (root.lookup("#tabs") as TabPane).selectionModel.select(1)
            Keys.press(root, KeyCode.O, shortcut = true)
        }

        assertEquals(listOf("save", "choose"), fired)
    }

    /** Test 2: several keys, separated by commas, fire the same button. */
    @Test
    fun severalKeysFireTheSameButton() {
        FxThread.run {
            val root = window()
            Keys.press(root, KeyCode.R, shortcut = true)
            Keys.press(root, KeyCode.F5)
        }

        assertEquals(listOf("refresh", "refresh"), fired)
    }
}
