package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.EditSettings
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Labeled
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import java.time.Duration
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The settings dialog's view (DEC Q151, P6, P7): its texts, the spinner minimums and what its buttons do. */
class SettingsControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val port = FakeSettingsPort()
    private val model = SettingsModel(port, ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort(), FakePlaylistServiceConnectionPort(), messages, now, now)
    private val asked = mutableListOf<String>()
    private var chosenScript: String? = "/home/u/neu.sh"
    private val views = FxmlViews(messages) { SettingsController { _, title, initial -> asked += "$title | $initial"; chosenScript } }

    /** A spinner's editor is no child until a skin is applied, so its text is read directly; hidden nodes show nothing. */
    private fun texts(node: Node): List<String> = if (!node.isVisible) emptyList() else
        listOfNotNull((node as? Labeled)?.text, (node as? TextField)?.text, (node as? Spinner<*>)?.editor?.text)
        .plus((node as? TitledPane)?.content?.let(::texts) ?: emptyList())
        // BUG5b: each shown section's heading and page (the pages are inside a ScrollPane, which has no children yet).
        .plus((node as? ink.stroh.stfuok.keys.SettingsPages)?.pages?.filter { it.isVisible }?.flatMap { listOf(it.text) + texts(it) } ?: emptyList())
        .plus((node as? Parent)?.childrenUnmodifiable?.flatMap(::texts) ?: emptyList())
        .filter { it.isNotEmpty() }

    private fun <T> withView(block: (Parent, SettingsController) -> T): T = FxThread.run {
        model.open()
        val (root, controller) = views.loadWithController<SettingsController>("settings")
        controller.bind(model)
        block(root, controller)
    }

    private fun button(root: Parent, text: String) = root.lookupAll(".button").map { it as Button }.first { it.text == text }

    @Test
    fun theDialogShowsItsGroupsLabelsAndTheStoredValues() {
        val texts = withView { root, _ -> texts(root) }

        assertEquals(
            listOf(
                "Ordnerüberwachung",
                "Abfrageintervall ohne Ordnerüberwachung (Sekunden):", "10",
                "Ordner regelmäßig zusätzlich durchsuchen",
                "Intervall (Minuten):", "10",
                "Wartezeit, bis eine Datei fertig ist (Sekunden):", "5",
                "Ignorierte Dateien (mit ; getrennt):", "*.part;*.tmp;*.crdownload",
                "Templates",
                "Neue Templates sind standardmäßig speziell für Kinder",
                "Aktion am Ende",
                "Befehlszeile:", "Programm schließen, wenn der Befehl startet",
                "Skript:", "...", "Programm schließen, wenn das Skript startet",
                "Updates", "Neue Funktionen beim Start anzeigen", "Vorabversionen anbieten",
                "Playlistservice", "Playlistservice verwenden", "Adresse:", "localhost", "Zugangsschlüssel:",
                "Zertifikat: keines", "Vergessen", "Verbindung testen",
                "Oberfläche", "Kein Tray-Symbol sichtbar", "Darstellung:",
                "Speichern", "Abbrechen",
            ),
            texts,
        )
    }

    /** DEC Q259: the "Templates" checkbox and the language choice start at the left like the other groups' content. */
    @Test
    fun theSingleControlsOfAGroupAreLeftAligned() {
        val lefts = withView { root, controller ->
            javafx.scene.Scene(root, 600.0, 750.0)
            root.applyCss()
            root.layout()
            listOf(controller.madeForKidsDefault, controller.language, controller.showReleaseNotes).map { it.localToScene(0.0, 0.0).x }
        }

        assertEquals(1, lefts.toSet().size, "left edges: $lefts")
    }

    /** DEC Q242: group "Oberfläche" (KB4, before "Sprache") offers each language by its own name and sets the model's language. */
    @Test
    fun theLanguageIsChosenByItsOwnName() {
        val (shown, chosen) = withView { _, controller ->
            val combo = controller.language
            val shown = combo.items.map { combo.converter.toString(it) } + combo.converter.toString(combo.value)
            combo.value = "en"
            shown to model.language.get()
        }

        assertEquals(listOf("Deutsch", "English", "Deutsch"), shown)
        assertEquals("en", chosen)
    }

    /** DEC Q151, P6: the spinners start at the domain minimums and have no maximum besides the Int range. */
    @Test
    fun theSpinnersHaveTheDomainMinimums() {
        val limits = withView { _, controller ->
            listOf(controller.pollingSeconds, controller.safetyRescanMinutes, controller.stabilitySeconds).map {
                val factory = it.valueFactory as SpinnerValueFactory.IntegerSpinnerValueFactory
                factory.min to factory.max
            }
        }

        assertEquals(listOf(2 to Int.MAX_VALUE, 1 to Int.MAX_VALUE, 1 to Int.MAX_VALUE), limits)
    }

    /** DEC P6: the minutes can only be changed while the rescan is on. */
    @Test
    fun theRescanSpinnerIsDisabledWhileTheRescanIsOff() {
        val disabled = withView { _, controller ->
            val on = controller.safetyRescanMinutes.isDisabled
            controller.safetyRescanOn.isSelected = false
            on to controller.safetyRescanMinutes.isDisabled
        }

        assertEquals(false to true, disabled)
    }

    /** DEC P7: "Speichern" saves what the fields show, also a number typed but not yet confirmed. */
    @Test
    fun saveStoresTheFieldsIncludingTypedNumbers() {
        withView { root, controller ->
            controller.pollingSeconds.editor.text = "45"
            controller.stabilitySeconds.valueFactory.value = 8
            controller.ignoredFiles.text = "*.tmp"
            controller.madeForKidsDefault.isSelected = true
            button(root, "Speichern").fire()
        }

        assertEquals(
            listOf(EditSettings(Duration.ofSeconds(45), Duration.ofMinutes(10), Duration.ofSeconds(8), "*.tmp", madeForKidsDefault = true)),
            port.saved,
        )
    }

    /** KB4 P7: group "Oberfläche" holds the language and "Kein Tray-Symbol sichtbar"; the box shows, saves and tells the change. */
    @Test
    fun theTrayCheckBoxIsShownSavedAndTold() {
        port.stored = port.stored.copy(noVisibleTray = true)
        val told = mutableListOf<Boolean>()
        model.onTrayChanged = { told += it }
        val shown = withView { root, controller ->
            val group = (root as ink.stroh.stfuok.keys.SettingsPages).pages.single { it.text == "Oberfläche" }
            val before = controller.noVisibleTray.isSelected
            controller.noVisibleTray.isSelected = false
            button(root, "Speichern").fire()
            listOf("$before", controller.noVisibleTray.text, "${controller.noVisibleTray in group.lookupAll(".check-box")}")
        }

        assertEquals(listOf("true", "Kein Tray-Symbol sichtbar", "true"), shown)
        assertEquals(listOf(false), port.saved.map { it.noVisibleTray })
        assertEquals(listOf(false), told)
    }

    /** AC4b test 2, P1 (DEC X11): "Darstellung" in group "Oberfläche": four choices in order, shown, saved and told. */
    @Test
    fun theAppearanceIsShownSavedAndTold() {
        port.stored = port.stored.copy(appearance = ink.stroh.stfuok.core.domain.Appearance.DARK)
        val told = mutableListOf<ink.stroh.stfuok.core.domain.Appearance>()
        model.onAppearanceChanged = { told += it }
        val shown = withView { root, controller ->
            val group = (root as ink.stroh.stfuok.keys.SettingsPages).pages.single { it.text == "Oberfläche" }
            val choices = controller.appearance.items.map { controller.appearance.converter.toString(it) }
            val before = controller.appearance.value
            controller.appearance.value = ink.stroh.stfuok.core.domain.Appearance.HIGH_CONTRAST
            button(root, "Speichern").fire()
            listOf(choices, before, controller.appearance in group.lookupAll(".combo-box"))
        }

        assertEquals(listOf(listOf("Wie das System", "Hell", "Dunkel", "Hoher Kontrast"), ink.stroh.stfuok.core.domain.Appearance.DARK, true), shown)
        assertEquals(listOf(ink.stroh.stfuok.core.domain.Appearance.HIGH_CONTRAST), port.saved.map { it.appearance })
        assertEquals(listOf(ink.stroh.stfuok.core.domain.Appearance.HIGH_CONTRAST), told)
    }

    /** DEC P7: "Abbrechen" saves nothing. */
    @Test
    fun cancelSavesNothing() {
        withView { root, controller ->
            controller.pollingSeconds.valueFactory.value = 30
            button(root, "Abbrechen").fire()
        }

        assertEquals(listOf("settings"), port.calls)
    }

    /** DEC V1, V2: the end action fields show the stored values and edit the model. */
    @Test
    fun theEndActionFieldsEditTheModel() {
        port.stored = port.stored.copy(endActions = ink.stroh.stfuok.core.domain.EndActionSettings("backup.sh", scriptPath = "/home/u/end.sh"))

        val shown = withView { _, controller ->
            val before = listOf(controller.commandLine.text, controller.scriptPath.text)
            controller.commandLine.text = "echo fertig"
            controller.closeAppWhenCommandStarts.isSelected = true
            controller.closeAppWhenScriptStarts.isSelected = true
            before
        }

        assertEquals(listOf("backup.sh", "/home/u/end.sh"), shown)
        assertEquals(listOf(true, true, "echo fertig"), listOf(model.closeAppWhenCommandStarts.get(), model.closeAppWhenScriptStarts.get(), model.commandLine.get()))
    }

    /** DEC V2: "..." asks for the script, starting at the current one; cancelling keeps the field. */
    @Test
    fun theScriptIsChosenWithAFileChooser() {
        port.stored = port.stored.copy(endActions = ink.stroh.stfuok.core.domain.EndActionSettings(scriptPath = "/home/u/end.sh"))

        val paths = withView { _, controller ->
            controller.chooseScriptButton.fire()
            val chosen = controller.scriptPath.text
            chosenScript = null
            controller.chooseScriptButton.fire()
            listOf(chosen, controller.scriptPath.text)
        }

        assertEquals(listOf("/home/u/neu.sh", "/home/u/neu.sh"), paths)
        assertEquals(listOf("Skript wählen | /home/u/end.sh", "Skript wählen | /home/u/neu.sh"), asked)
    }

    /** PS7b P5, P6: the group's fields work only while the service is used; "Vergessen" only with a certificate. */
    @Test
    fun thePlaylistServiceFieldsAreDisabledWhileItIsOffAndForgettingNeedsACertificate() {
        val states = withView { _, controller ->
            fun disabled() = listOf(
                controller.playlistServiceAddress, controller.playlistServiceKey, controller.testConnectionButton, controller.forgetCertificateButton,
            ).map { it.isDisabled }
            val off = disabled()
            controller.playlistServiceOn.isSelected = true
            val on = disabled()
            model.playlistService.fingerprint.set("AB:CD")
            listOf(off, on, disabled())
        }

        assertEquals(listOf(listOf(true, true, true, true), listOf(false, false, false, true), listOf(false, false, false, false)), states)
    }

    @Test
    fun forgetClearsTheShownCertificate() {
        val shown = withView { _, controller ->
            controller.playlistServiceOn.isSelected = true
            model.playlistService.fingerprint.set("AB:CD")
            controller.forgetCertificateButton.fire()
            controller.playlistServiceCertificate.text
        }

        assertEquals("Zertifikat: keines", shown)
    }

    /** CS6 tests 5-7 (P9): on Windows the last group holds the folder with its label, "Durchsuchen..." and the check's answer. */
    @Test
    fun onWindowsTheLastGroupIsLegacyCSharpSupportWithItsFolder() {
        val legacy = ink.stroh.stfuok.adapter.ui.FakeLegacyCSharpSupportPort().apply { folder = "C:\\stfu" }
        val withLegacy = SettingsModel(
            port, ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort(), FakePlaylistServiceConnectionPort(), messages, now, now,
            legacyCSharpSupport = legacy, windows = true,
        )
        val chosen = mutableListOf<String>()
        val folders = FxmlViews(messages) { SettingsController(folders = { _, title, initial -> chosen += "$title | $initial"; "D:\\alt" }) }

        val shown = FxThread.run {
            withLegacy.open()
            val (root, controller) = folders.loadWithController<SettingsController>("settings")
            controller.bind(withLegacy)
            val groups = (root as ink.stroh.stfuok.keys.SettingsPages).pages
            val label = controller.legacyCSharpGroup.lookupAll(".label").map { it as javafx.scene.control.Label }
                .first { it.labelFor == controller.legacyCSharpFolder }
            controller.chooseLegacyCSharpFolder()
            listOf(
                groups.last().text, "${groups.last().isVisible}", label.text, controller.legacyCSharpFolder.text,
                controller.legacyCSharpResult.text, withLegacy.legacyCSharp.folder.get(),
            )
        }

        assertEquals(
            listOf("Legacy C# Support", "true", "Ordner der alten STFU-Installation (Legacy C# Support)", "D:\\alt", messages.text("legacyCSharp.met"), "D:\\alt"),
            shown,
        )
        assertEquals(listOf("Ordner der alten STFU-Installation wählen | C:\\stfu"), chosen)
    }

    private val legacy = ink.stroh.stfuok.adapter.ui.FakeLegacyCSharpSupportPort().apply { folder = "C:\\stfu" }
    private val withLegacy by lazy {
        SettingsModel(
            port, ink.stroh.stfuok.adapter.ui.update.FakeUpdatePort(), FakePlaylistServiceConnectionPort(), messages, now, now,
            legacyCSharpSupport = legacy, windows = true,
        )
    }

    private fun missingProgram(folder: String) =
        ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.PROGRAM, folder)

    /** BUG4 test 8: a folder chosen with "Durchsuchen..." is checked at once, and its answer shown. */
    @Test
    fun aFolderChosenWithBrowseIsCheckedAtOnce() {
        legacy.answers["D:\\alt"] = missingProgram("D:\\alt")
        val views = FxmlViews(messages) { SettingsController(folders = { _, _, _ -> "D:\\alt" }) }

        val shown = FxThread.run {
            withLegacy.open()
            val (_, controller) = views.loadWithController<SettingsController>("settings")
            controller.bind(withLegacy)
            legacy.calls.clear()
            controller.chooseLegacyCSharpFolder()
            controller.legacyCSharpResult.text
        }

        assertEquals(listOf("check D:\\alt"), legacy.calls)
        assertEquals(ink.stroh.stfuok.adapter.ui.templates.LegacyCSharpTexts.message(missingProgram("D:\\alt"), messages), shown)
    }

    /**
     * BUG4 test 9, P1: a typed folder is not checked on every character, but when the field is left. (Enter saves the
     * dialog, as before: Q385.)
     */
    @Test
    fun aTypedFolderIsCheckedWhenTheFieldIsLeft() {
        val views = FxmlViews(messages) { SettingsController() }

        val calls = FxThread.run {
            withLegacy.open()
            val (root, controller) = views.loadWithController<SettingsController>("settings")
            controller.bind(withLegacy)
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() }
            try {
                legacy.calls.clear()
                val field = controller.legacyCSharpFolder
                // BUG5b: the field is on the page "Legacy C# Support", which is shown first; it is left to the list.
                controller.settingsPages.showPageOf(field)
                listOf("D", "D:", "D:\\a").forEach { field.text = it }
                val typing = legacy.calls.toList()
                controller.settingsPages.sections.requestFocus()
                val left = legacy.calls.toList()
                field.requestFocus()
                controller.settingsPages.sections.requestFocus()
                listOf(typing, left, legacy.calls.toList())
            } finally {
                stage.close()
            }
        }

        assertEquals(listOf(emptyList(), listOf("check D:\\a"), listOf("check D:\\a")), calls)
    }

    /** BUG5 test 16 (BUG5b, DEC Q377): the groups are sections with their pages, in the order of the groups before. */
    @Test
    fun theGroupsAreSectionsInTheirOrderAndLegacyCSharpSupportIsLastOnWindows() {
        val headings = listOf("Ordnerüberwachung", "Templates", "Aktion am Ende", "Updates", "Playlistservice", "Oberfläche")
        val elsewhere = withView { root, _ -> (root as ink.stroh.stfuok.keys.SettingsPages).sections.items.map { it.text } }
        val onWindows = FxThread.run {
            withLegacy.open()
            val (root, controller) = FxmlViews(messages) { SettingsController() }.loadWithController<SettingsController>("settings")
            controller.bind(withLegacy)
            (root as ink.stroh.stfuok.keys.SettingsPages).sections.items.map { it.text }
        }

        assertEquals(headings, elsewhere)
        assertEquals(headings + "Legacy C# Support", onWindows)
    }

    /** BUG5 test 17, P8: a refused value on another page: its page is shown with the field focused, then the message. */
    @Test
    fun aRefusedValueShowsItsPageWithTheFieldFocused() {
        port.saveRefusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(
            ink.stroh.stfuok.core.port.inbound.ErrorCode.INVALID_SETTING, listOf("pollingInterval", "1"),
        )
        val shown = FxThread.run {
            model.open()
            val (root, controller) = views.loadWithController<SettingsController>("settings")
            controller.bind(model)
            val stage = javafx.stage.Stage().apply { scene = javafx.scene.Scene(root); show() }
            try {
                controller.settingsPages.sections.selectionModel.select(controller.settingsPages.pages.single { it.text == "Oberfläche" })
                button(root, "Speichern").fire()
                val focused = generateSequence(stage.scene.focusOwner) { it.parent }.any { it === controller.pollingSeconds }
                listOf(controller.settingsPages.shownPage?.text, "$focused")
            } finally {
                stage.close()
            }
        }

        assertEquals(listOf("Ordnerüberwachung", "true"), shown)
    }

    /** CS6 test 6, Q362: on macOS and Linux the group is not shown and takes no room. */
    @Test
    fun onOtherSystemsTheGroupIsNotThere() {
        val group = withView { root, _ -> (root as ink.stroh.stfuok.keys.SettingsPages).pages.last() }

        assertEquals(listOf("Legacy C# Support", "false", "false"), listOf(group.text, "${group.isVisible}", "${group.isManaged}"))
    }
}
