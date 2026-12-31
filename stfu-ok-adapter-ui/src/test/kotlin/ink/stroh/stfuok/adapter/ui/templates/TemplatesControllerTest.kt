package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.scene.control.TextArea
import javafx.scene.control.TextField
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The window "Templates bearbeiten" (DEC Q171, Q173, Q174): its controls follow the [TemplateEditModel]. */
class TemplatesControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val channel = AccountId("UC1")
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val templates = FakeTemplatePort().apply {
        templates += Template(
            TemplateId(1), channel, name = "Let's Play", title = "Teil <nummer>", description = "<ort>", preparationScript = "p()",
            extraJars = "/a.jar", plannedVideos = listOf(PlannedVideo("Teil 1", mapOf("nummer" to "1", "ort" to ""))),
        )
        templates += Template(TemplateId(2), channel, name = "Vlog")
    }
    private val legacy = ink.stroh.stfuok.adapter.ui.FakeLegacyCSharpSupportPort()
    private val model = TemplateEditModel(
        accounts, templates, FakeCatalog(), ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort(), messages, now, now,
        legacyCSharpSupport = legacy, windows = true,
    )
    private val chooserCalls = mutableListOf<String>()
    private val views = FxmlViews(messages) { TemplatesController() }
    private val chosenFiles = ArrayDeque<String?>()
    private val answers = ArrayDeque<String?>()
    private val questions = mutableListOf<String>()
    private var confirmed = false

    private fun <T> withWindow(block: (TemplatesController) -> T): T = FxThread.run {
        val (_, controller) = views.loadWithController<TemplatesController>("templates")
        controller.bind(
            model,
            files = { _, title, _, filter -> chosenFiles.removeFirstOrNull().also { chooserCalls += "$title $filter" } },
            ask = { answers.removeFirstOrNull() },
            confirm = { question -> questions += question; confirmed },
        )
        model.open()
        block(controller)
    }

    /** DEC Q258: the list's buttons ("+", "↑", "↓", "-", "x", "⁂") all have one width, the widest. */
    @Test
    fun theListButtonsHaveOneWidth() {
        val widths = FxThread.run {
            val root = views.load("templates")
            javafx.scene.Scene(root, 1000.0, 680.0)
            root.applyCss()
            root.layout()
            (root.lookup(".tool-column") as javafx.scene.Parent).childrenUnmodifiable.map { (it as javafx.scene.control.Button).width }
        }

        assertEquals(6, widths.size)
        assertEquals(1, widths.toSet().size, "widths: $widths")
    }

    /** DEC Q258: expert mode lists the values of every script in a table: name, meaning, example. */
    @Test
    fun theVariablesAreATable() {
        val rows = withWindow { controller ->
            val table = controller.variables
            table.items.map { row -> table.columns.joinToString(" | ") { it.getCellData(row).toString() } } + table.columns.map { it.text }
        }

        assertEquals(
            listOf(
                "file | der ganze Pfad | C:\\video\\test.mp4",
                "filename | der Name ohne Endung | test",
                "fileext | die Endung mit Punkt | .mp4",
                "filenameext | der Name mit Endung | test.mp4",
                "folder | der Ordner | C:\\video",
                "foldername | der Name des Ordners | video",
                "template | der Name des Templates | Let's Play",
                "Name", "Bedeutung", "Beispiel für C:\\video\\test.mp4",
            ),
            rows,
        )
    }

    /** DEC Q258: the built-in functions are Kotlin in a read-only, highlighted editor, explained by comments. */
    @Test
    fun theFunctionsAreReadOnlyKotlin() {
        val (editable, lines) = withWindow { controller -> controller.functions.isEditable to controller.functions.text.lines() }

        assertEquals(false, editable)
        assertEquals(
            listOf("fun ReadFile(path: String): String", "fun FindNumber(input: String, numberToFind: Int = 1): String", "fun RemoveLeadingZeros(input: String): String"),
            lines.filter { it.startsWith("fun ") },
        )
        assertEquals(true, lines.filter { it.isNotBlank() }.all { it.startsWith("//") || it.startsWith("fun ") })
    }

    /** DEC Q258: the tabs' content has a border and keeps 10 px inside it. */
    @Test
    fun theTabContentHasABorder() {
        val area = FxThread.run {
            val root = views.load("templates")
            javafx.scene.Scene(root, 1000.0, 680.0)
            root.applyCss()
            val area = root.lookup(".tab-pane > .tab-content-area") as javafx.scene.layout.Region
            listOf(area.padding, area.border?.strokes?.isNotEmpty())
        }

        assertEquals(listOf(javafx.geometry.Insets(10.0), true), area)
    }

    /** DEC Q171: selecting fills the fields; the scripting tab shows only in expert mode; scripts are in the editors. */
    @Test
    fun selectingFillsTheFieldsAndExpertModeShowsTheScripting() {
        val shown = withWindow { c ->
            c.list.selectionModel.select(0)
            val before = c.tabs.tabs.map { it.text }
            c.expertMode.isSelected = true
            listOf(c.title.text, c.titleCount.text, c.preparationScript.text, c.extraJars.text, "${c.tabs.tabs.size}", before.joinToString())
        }

        assertEquals(
            listOf("Teil <nummer>", "Länge Titel: 13 / 100 Zeichen", "p()", "/a.jar", "7", "Allgemein, Veröffentlichung, Sonstiges, Playlists, Videos planen, Benachrichtigungen"),
            shown,
        )
    }

    /** DEC Q171: switching away from unsaved changes asks; "no" keeps the template, "yes" switches. */
    @Test
    fun switchingWithUnsavedChangesAsks() {
        val names = withWindow { c ->
            c.list.selectionModel.select(0)
            c.title.text = "anders"
            c.list.selectionModel.select(1)
            val kept = model.name.get()
            confirmed = true
            c.list.selectionModel.select(1)
            listOf(kept, model.name.get(), "${c.list.selectionModel.selectedIndex}")
        }

        assertEquals(listOf("Let's Play", "Vlog", "1"), names)
        assertEquals(List(2) { "Es gibt ungespeicherte Änderungen. Sollen sie verworfen werden?" }, questions)
    }

    /** DEC Q167, Q173: "+" asks the name; "x" asks first; "JAR hinzufügen..." appends the chosen file; "..." sets the thumbnail. */
    @Test
    fun theButtonsAskAndChooseThroughTheirSeams() {
        answers += listOf(null, "Shorts")
        chosenFiles += listOf("/jars/b.jar", "/thumbs/t.png")

        withWindow { c ->
            c.addTemplate()
            c.addTemplate()
            c.list.selectionModel.select(0)
            c.addJar()
            c.chooseThumbnail()
            c.removeAll()
        }

        assertEquals(listOf("create Shorts"), templates.calls.filter { it.startsWith("create") })
        assertEquals("/a.jar\n/jars/b.jar" to "/thumbs/t.png", model.extraJars.get() to model.thumbnail.get())
        assertEquals(listOf("Sollen wirklich alle Templates in den Papierkorb verschoben werden?"), questions)
        assertEquals(emptyList(), templates.calls.filter { it.startsWith("removeAll") })
    }

    /** DEC Q170: a planned video shows its fields; a field only in the description is multi-line; edits go to the model. */
    @Test
    fun aPlannedVideoShowsItsFieldsForEditing() {
        val rows = withWindow { c ->
            c.list.selectionModel.select(0)
            c.tabs.selectionModel.select(c.plannedTab)
            c.plannedList.selectionModel.select(0)
            val editors = c.plannedFields.children.filter { it is TextField || it is TextArea }
            (editors[1] as TextArea).text = "Höhle"
            listOf(editors.map { it::class.simpleName }.joinToString(), c.plannedList.items.joinToString())
        }

        assertEquals(listOf("TextField, TextArea", "Teil 1 (alles ausgefüllt)"), rows)
    }

    /** DEC Q183: "Sichtbarkeit" is on "Veröffentlichung"; the checkbox needs "Privat", the publish times need the checkbox. */
    @Test
    fun thePublishTabEnablesItsPartsStepByStep() {
        templates.templates[1] = templates.templates[1].copy(privacy = ink.stroh.stfuok.core.domain.Privacy.PUBLIC)
        val states = withWindow { c ->
            c.list.selectionModel.select(1)
            val publicOne = listOf(c.shouldPublishAt.isDisabled, c.publishGroup.isDisabled)
            c.privacy.selectionModel.select(2)
            val privateOne = listOf(c.shouldPublishAt.isDisabled, c.publishGroup.isDisabled)
            c.shouldPublishAt.isSelected = true
            listOf(publicOne, privateOne, listOf(c.shouldPublishAt.isDisabled, c.publishGroup.isDisabled), c.privacy.parent.parent == c.publishTab.content)
        }

        assertEquals(listOf(listOf(true, true), listOf(false, true), listOf(false, false), true), states)
    }

    /** Old W6 "Veröffentlichungszeiten": weekday, time and "Hinzufügen" add rows; the buttons work on the selected rows. */
    @Test
    fun thePublishTimesAreEditedThroughTheTableAndItsButtons() {
        val shown = withWindow { c ->
            c.list.selectionModel.select(1)
            c.shouldPublishAt.isSelected = true
            c.slotWeekday.selectionModel.select(1)
            c.slotHour.valueFactory.value = 18
            c.slotMinute.valueFactory.value = 0
            c.addSlotButton.fire()
            c.slotWeekday.selectionModel.select(3)
            c.addSlotButton.fire()
            c.slotTable.selectionModel.clearAndSelect(1)
            c.plusWeekButton.fire()
            c.slotUpButton.fire()
            val rows = c.slotTable.items.map { "${it.day} ${it.time} ${it.skip}" }
            val selected = c.slotTable.selectionModel.selectedIndices.toList()
            c.nextUpload.value = java.time.LocalDateTime.parse("2026-12-20T18:00")
            listOf(c.slotTable.columns.map { it.text }, rows, selected, model.nextUpload.get())
        }

        assertEquals(
            listOf(
                listOf("Wochentag", "Zeit", "Tage überspringen"),
                listOf("Mittwoch 18:00 Uhr 7 Tage", "Montag 18:00 Uhr 0 Tage"),
                listOf(0),
                java.time.LocalDateTime.parse("2026-12-20T18:00"),
            ),
            shown,
        )
    }

    /** DEC Q190, Q194, Q196: the tabs "Playlists" and "Benachrichtigungen" show the template's editors. */
    @Test
    fun thePlaylistAndNotificationTabsShowTheEditors() {
        val shown = withWindow { c ->
            c.list.selectionModel.select(0)
            c.playlistTarget.add.isSelected = true
            c.notificationSettings.rows[0].desktop.isSelected = true
            listOf(c.playlistTarget.hint.isVisible, c.notificationSettings.rows.size, c.notificationSettings.mailHint.isVisible)
        }

        assertEquals(listOf(true, 4, true), shown)
        assertEquals(true to true, model.playlistTarget.add.get() to model.notifications.desktop[0].get())
    }

    /** DEC Q233, Q234: the scripts complete everywhere, the text fields only in code blocks; the template's fields are offered. */
    @Test
    fun theEditorsComplete() {
        val shown = withWindow { c ->
            c.list.selectionModel.select(0)
            var root: javafx.scene.Parent = c.tabs
            while (root.parent != null) root = root.parent
            javafx.stage.Stage().apply { scene = javafx.scene.Scene(root) }.show()
            fun ctrlSpace(node: javafx.scene.Node) = javafx.event.Event.fireEvent(
                node, javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", javafx.scene.input.KeyCode.SPACE, false, true, false, false),
            )
            c.preparationScript.replaceText("val x = num")
            c.preparationScript.moveTo(11)
            ctrlSpace(c.preparationScript)
            val inScript = c.completions.getValue(c.preparationScript).labels()
            c.completions.getValue(c.preparationScript).close()
            c.title.text = "Teil num"
            c.title.positionCaret(8)
            ctrlSpace(c.title)
            val outsideBlock = c.completions.getValue(c.title).isShowing
            listOf(inScript, outsideBlock, c.completions.size)
        }

        assertEquals(listOf(listOf("nummer"), false, 5), shown)
    }

    /** AC3 test 9, P7: the counts under the template's fields are their help. */
    @Test
    fun theCountsUnderTheFieldsAreTheirHelp() {
        val help = withWindow { controller ->
            listOf(controller.title, controller.description, controller.tags).map { it.accessibleHelp } to
                listOf(controller.titleCount, controller.descriptionCount, controller.tagsCount).map { it.text }
        }

        assertEquals(help.second, help.first)
    }

    /**
     * CS6 tests 4, 7, 8 (P2, P6-P8): the box, its line and its message are the scripting tab's last items; a ticked box
     * adds the C# functions after the Kotlin ones and turns the JARs into assemblies; the box's help holds line and message.
     */
    @Test
    fun theLegacyBoxIsTheScriptingTabsLastItemAndChangesItsTabs() {
        val missing = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.ROSLYN, "Microsoft.CodeAnalysis.dll")
        legacy.answer = missing
        chosenFiles += "C:\\libs\\Extra.dll"

        val shown = withWindow { c ->
            c.list.selectionModel.select(1)
            c.expertMode.isSelected = true
            val content = c.scriptingTab.content as javafx.scene.layout.VBox
            val last = content.children.takeLast(3).map { it.id }
            val before = c.scriptingTabs.tabs.map { it.text }
            c.legacyCSharp.isSelected = true
            val ticked = c.scriptingTabs.tabs.map { it.text }
            c.addJar()
            listOf(
                last, before, ticked, c.addJarButton.text, c.legacyCSharpMessage.text, c.legacyCSharpMessage.isWrapText,
                "legacy-warning" in c.legacyCSharpMessage.styleClass, c.legacyCSharp.accessibleHelp, c.csharpFunctions.isEditable,
                c.csharpFunctions.text.lines().filter { it.contains("(") && !it.startsWith("//") },
            )
        }

        assertEquals(listOf("legacyCSharp", "legacyCSharpNote", "legacyCSharpMessage"), shown[0])
        assertEquals(
            listOf("Systemfunktionen (read-only)", "Verwendbare Variablen (read-only)", "Referenzierte JARs", "Upload-Vorbereitungsskript", "Upload-Nachbereitungsskript"),
            shown[1],
        )
        assertEquals(
            listOf(
                "Systemfunktionen (read-only)", "C#-Standardfunktionen (read-only)", "Verwendbare Variablen (read-only)", "Referenzierte Assemblies",
                "Upload-Vorbereitungsskript", "Upload-Nachbereitungsskript",
            ),
            shown[2],
        )
        val message = LegacyCSharpTexts.message(missing, messages)
        assertEquals(listOf<Any>("Assembly hinzufügen...", message, true, true, "${messages.text("legacyCSharp.note")} $message", false), shown.subList(3, 9))
        assertEquals(listOf("ReadFile(path)", "FindNumber(input, numberToFind = 1)", "RemoveLeadingZeros(input)"), shown[9])
        assertEquals(listOf("Assembly-Datei wählen *.dll"), chooserCalls)
        assertEquals("C:\\libs\\Extra.dll", model.extraJars.get())
    }
}
