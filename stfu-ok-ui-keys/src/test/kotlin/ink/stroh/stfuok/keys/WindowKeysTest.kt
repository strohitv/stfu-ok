package ink.stroh.stfuok.keys

import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.TabPane
import javafx.scene.input.KeyCode
import kotlin.test.Test
import kotlin.test.assertEquals

/** KB3 part A: the keys of a window, written in its FXML (P2, P3). */
class WindowKeysTest {
    private val german = java.util.Locale.of("de")

    /** Loads a test window of src/test/resources/test-ui (its texts are written in it). */
    private fun load(view: String): Parent = javafx.fxml.FXMLLoader(WindowKeysTest::class.java.getResource("/test-ui/$view.fxml")).load()
    private val fired = mutableListOf<String>()

    /** The test window in a scene with its skins and WindowKeys; every button records when it fires. */
    private fun window(language: String = "de", os: String = "Linux"): Parent {
        val root = load("window-keys")
        val scene = Scene(root)
        root.applyCss()
        root.lookupAll(".button").filterIsInstance<Button>().forEach { button -> button.setOnAction { fired += button.id } }
        WindowKeys.install(scene, java.util.Locale.of(language), os)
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

    /** Test 3, DEC Q340 a: the tooltips name the keys, as the menu writes them (DEC Q339 a). */
    @Test
    fun theTooltipsNameTheKeys() {
        val ids = listOf("refresh", "choose", "save", "cancel")
        val tips = FxThread.run {
            listOf("de" to "Linux", "en" to "Windows 11", "de" to "Mac OS X").map { (language, os) ->
                val root = window(language, os)
                ids.map { root.button(it).tooltip?.text }
            }
        }

        // On macOS JavaFX's own texts stay (its symbols there; this JVM's platform decides what JavaFX writes).
        fun javaFx(key: String) = javafx.scene.input.KeyCombination.valueOf(key).displayText
        assertEquals(
            listOf(
                listOf("Neu lesen (Strg+R, F5)", "Strg+O", "Enter, Strg+S", "Esc"),
                listOf("Neu lesen (Ctrl+R, F5)", "Ctrl+O", "Enter, Ctrl+S", "Esc"),
                listOf("Neu lesen (${javaFx("Shortcut+R")}, ${javaFx("F5")})", javaFx("Shortcut+O"), "${javaFx("Enter")}, ${javaFx("Shortcut+S")}", javaFx("Esc")),
            ),
            tips,
        )
    }

    /** Test 4, DEC Q261 a: Esc first leaves a text field; the next Esc is the cancel button; elsewhere Esc cancels at once. */
    @Test
    fun escFirstLeavesEveryKindOfTextField() {
        val steps = FxThread.run {
            val root = window()
            val stage = javafx.stage.Stage().apply { scene = root.scene; show() }
            try {
                listOf("field", "password", "area", "combo", "spinner", "check").map { id ->
                    fired.clear()
                    val node = root.lookup("#$id")
                    node.requestFocus()
                    val focused = stage.scene.focusOwner === node
                    Keys.press(node, KeyCode.ESCAPE)
                    val first = (stage.scene.focusOwner !== node) to fired.toList()
                    Keys.press(stage.scene.focusOwner ?: root, KeyCode.ESCAPE)
                    "$id focused=$focused left=${first.first} first=${first.second} then=$fired"
                }
            } finally {
                stage.hide()
            }
        }

        assertEquals(
            listOf("field", "password", "area", "combo", "spinner").map { "$it focused=true left=true first=[] then=[cancel]" } +
                "check focused=true left=false first=[cancel] then=[cancel, cancel]",
            steps,
        )
    }

    /** Test 5, P5: Strg+S confirms from a multi-line field, where Enter adds a line; Enter in a single-line field is the default button. */
    @Test
    fun enterAndStrgSInTextFields() {
        val steps = FxThread.run {
            val root = window()
            val stage = javafx.stage.Stage().apply { scene = root.scene; show() }
            try {
                val area = root.lookup("#area") as javafx.scene.control.TextArea
                area.requestFocus()
                Keys.press(area, KeyCode.ENTER)
                val afterEnter = fired.toList() to area.text.count { it == '\n' }
                Keys.press(area, KeyCode.S, shortcut = true)
                val afterSave = fired.toList()
                val field = root.lookup("#field")
                field.requestFocus()
                Keys.press(field, KeyCode.ENTER)
                listOf(afterEnter, afterSave, fired.toList())
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf(emptyList<String>() to 1, listOf("save"), listOf("save", "save")), steps)
    }

    /** Test 19, part B PB2: the keys that change a list do nothing while a text field has the focus; Strg+N works there too. */
    @Test
    fun listKeysDoNothingInATextField() {
        val steps = FxThread.run {
            val root = window()
            val stage = javafx.stage.Stage().apply { scene = root.scene; show() }
            try {
                fun pressAll(): List<String> {
                    fired.clear()
                    listOf(KeyCode.DELETE to false, KeyCode.L to true, KeyCode.UP to true, KeyCode.DOWN to true, KeyCode.F2 to false, KeyCode.N to true).forEach { (code, shortcut) ->
                        Keys.press(stage.scene.focusOwner, code, shortcut = shortcut)
                    }
                    return fired.toList()
                }
                root.lookup("#items").requestFocus()
                val inList = pressAll()
                val field = root.lookup("#field") as javafx.scene.control.TextField
                field.text = "ab"
                field.requestFocus()
                field.positionCaret(0)
                listOf(inList, pressAll(), listOf(field.text))
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf(listOf("remove", "clear", "up", "down", "edit", "add"), listOf("add"), listOf("b")), steps)
    }

    /** Test 20, part B PB3: Esc in a window without a cancel button closes it; with one, the cancel button is pressed. */
    @Test
    fun escClosesAWindowWithoutACancelButton() {
        val closed = mutableListOf<String>()
        FxThread.run {
            listOf(true, false).forEach { withCancel ->
                val root = load("window-keys")
                val scene = Scene(root)
                root.applyCss()
                root.button("cancel").isCancelButton = withCancel
                root.button("cancel").setOnAction { fired += "cancel" }
                WindowKeys.install(scene, german, "Linux", close = { closed += "closed" })
                Keys.press(root, KeyCode.ESCAPE)
            }
        }

        assertEquals(listOf("cancel"), fired)
        assertEquals(listOf("closed"), closed)
    }

    /** Test 27, part C PC1: with `shortcutFor`, a key fires the button of the list that has the focus, and none without such a focus. */
    @Test
    fun aKeyForAListFiresOnlyWhileThatListHasTheFocus() {
        val fired = FxThread.run {
            val root = load("scoped-keys")
            val stage = javafx.stage.Stage().apply { scene = Scene(root); show() }
            try {
                WindowKeys.install(stage.scene, german, "Linux")
                KeyProbe.run { fired(stage.scene, shortcut(KeyCode.N, on = "first"), shortcut(KeyCode.N, on = "second"), shortcut(KeyCode.N, on = "field")) }
            } finally {
                stage.hide()
            }
        }

        assertEquals(listOf("addFirst", "addSecond", "-"), fired)
    }

    /** Part D: a window inside another (the playlist service window in the control program) may install the keys again; a key still fires once. */
    @Test
    fun installingTwiceStillFiresOnce() {
        FxThread.run {
            val root = window()
            WindowKeys.install(root.scene, german, "Linux")
            Keys.press(root, KeyCode.S, shortcut = true)
            root.button("save").tooltip.text.also { fired += it }
        }

        assertEquals(listOf("save", "Enter, Strg+S"), fired)
    }

    /** Part D: `shortcutOff` turns a key off for now (a start/stop pair on one key), `shortcutMac` is the key on macOS, a menu button's key opens it. */
    @Test
    fun aKeyCanBeOffDifferOnMacOsAndOpenAMenu() {
        val steps = FxThread.run {
            listOf("Linux", "Mac OS X").map { os ->
                val root = load("more-keys")
                val stage = javafx.stage.Stage().apply { scene = Scene(root); show() }
                try {
                    WindowKeys.install(stage.scene, german, os)
                    root.lookup("#stop").properties[WindowKeys.SHORTCUT_OFF] = true
                    val running = KeyProbe.run { fired(stage.scene, shortcut(KeyCode.U)) }
                    root.lookup("#stop").properties[WindowKeys.SHORTCUT_OFF] = false
                    root.lookup("#start").properties[WindowKeys.SHORTCUT_OFF] = true
                    val stopped = KeyProbe.run { fired(stage.scene, shortcut(KeyCode.U), shortcut(KeyCode.E), shortcut(KeyCode.COMMA), shortcut(KeyCode.D)) }
                    running + stopped + "${(root.lookup("#service") as javafx.scene.control.MenuButton).isShowing}"
                } finally {
                    stage.hide()
                }
            }
        }

        assertEquals(listOf(listOf("start", "stop", "settings", "-", "-", "true"), listOf("start", "stop", "-", "settings", "-", "true")), steps)
    }

    /** AC4 test 10, P6 (WCAG 1.4.13): Esc first closes a shown tooltip and does nothing else; then it does what it did. */
    @Test
    fun escFirstClosesAShownTooltip() {
        val seen = FxThread.run {
            val root = load("window-keys")
            val stage = javafx.stage.Stage().apply { scene = Scene(root); show() }
            root.button("cancel").isCancelButton = true
            root.button("cancel").setOnAction { fired += "cancel" }
            WindowKeys.install(stage.scene, german, "Linux")
            val tip = javafx.scene.control.Tooltip("Hilfe").also { it.show(stage) }
            Keys.press(root, KeyCode.ESCAPE)
            val afterFirst = listOf(tip.isShowing, fired.toList())
            Keys.press(root, KeyCode.ESCAPE)
            stage.hide()
            afterFirst + listOf(fired.toList())
        }

        assertEquals(listOf(false, emptyList<String>(), listOf("cancel")), seen)
    }
}
