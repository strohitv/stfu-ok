package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.completion.CodeAreaTarget
import ink.stroh.stfuok.adapter.ui.completion.CompletionPopup
import ink.stroh.stfuok.adapter.ui.completion.ScriptCompletion
import ink.stroh.stfuok.adapter.ui.completion.TextInputTarget
import ink.stroh.stfuok.adapter.ui.components.DateTimeField
import ink.stroh.stfuok.adapter.ui.components.NotificationSettingsEditor
import ink.stroh.stfuok.adapter.ui.components.PlaylistTargetEditor
import javafx.beans.binding.Bindings
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.fxml.FXML
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.SelectionMode
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.control.TextArea
import javafx.scene.control.TextField
import javafx.scene.control.TextInputControl
import javafx.scene.layout.VBox
import javafx.stage.Window
import java.time.LocalTime
import java.util.ResourceBundle

/**
 * Chooses a file (thumbnail, JAR, assembly; like DEC T7): a UI-local seam. Null when the user cancelled. [filter] is a
 * pattern such as "*.dll", or null for all files. JavaFX thread only.
 */
fun interface Files {
    fun choose(owner: Window?, title: String, initial: String?, filter: String?): String?
}

/**
 * Controller of the window "Templates bearbeiten" (DEC Q167-Q178, Q171), a Spring prototype without dependencies: the
 * window that opens it hands it the [TemplateEditModel], the file chooser, a name prompt and the question through [bind].
 * Unsaved changes are asked about before switching to another template (old behavior).
 */
class TemplatesController {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var list: ListView<String>
    @FXML lateinit var upButton: Button
    @FXML lateinit var downButton: Button
    @FXML lateinit var removeButton: Button
    @FXML lateinit var duplicateButton: Button
    @FXML lateinit var editBox: Node
    @FXML lateinit var name: TextField
    @FXML lateinit var expertMode: CheckBox
    @FXML lateinit var tabs: TabPane
    @FXML lateinit var title: TextField
    @FXML lateinit var titleCount: Label
    @FXML lateinit var description: TextArea
    @FXML lateinit var descriptionCount: Label
    @FXML lateinit var tags: TextField
    @FXML lateinit var tagsCount: Label
    @FXML lateinit var category: ComboBox<String>
    @FXML lateinit var language: ComboBox<String>
    @FXML lateinit var privacy: ComboBox<String>
    @FXML lateinit var license: ComboBox<String>
    @FXML lateinit var thumbnail: TextField
    @FXML lateinit var embeddable: CheckBox
    @FXML lateinit var publicStats: CheckBox
    @FXML lateinit var notifySubscribers: CheckBox
    @FXML lateinit var autoLevels: CheckBox
    @FXML lateinit var stabilize: CheckBox
    @FXML lateinit var madeForKids: CheckBox
    @FXML lateinit var publishTab: Tab
    @FXML lateinit var shouldPublishAt: CheckBox
    @FXML lateinit var publishGroup: Node
    @FXML lateinit var slotTable: TableView<SlotRow>
    @FXML lateinit var slotDayColumn: TableColumn<SlotRow, String>
    @FXML lateinit var slotTimeColumn: TableColumn<SlotRow, String>
    @FXML lateinit var slotSkipColumn: TableColumn<SlotRow, String>
    @FXML lateinit var slotUpButton: Button
    @FXML lateinit var slotDownButton: Button
    @FXML lateinit var plusDayButton: Button
    @FXML lateinit var minusDayButton: Button
    @FXML lateinit var plusWeekButton: Button
    @FXML lateinit var minusWeekButton: Button
    @FXML lateinit var slotWeekday: ComboBox<String>
    @FXML lateinit var slotHour: Spinner<Int>
    @FXML lateinit var slotMinute: Spinner<Int>
    @FXML lateinit var addSlotButton: Button
    @FXML lateinit var nextUpload: DateTimeField
    @FXML lateinit var playlistBox: VBox
    @FXML lateinit var notificationBox: VBox

    /** The editors of the tabs "Playlists" and "Benachrichtigungen" (DEC Q196), made with this view's bundle. */
    lateinit var playlistTarget: PlaylistTargetEditor
        private set
    lateinit var notificationSettings: NotificationSettingsEditor
        private set

    /** Expert mode: the values of every script (DEC Q258): name, meaning, example. */
    @FXML lateinit var variables: javafx.scene.control.TableView<ScriptVariable>

    /** Expert mode: the built-in functions as read-only Kotlin, explained by comments (DEC Q258). */
    @FXML lateinit var functions: ScriptArea

    @FXML fun initialize() {
        // AC3 P7: the count under a field is its help.
        listOf(title to titleCount, description to descriptionCount, tags to tagsCount)
            .forEach { (field, note) -> ink.stroh.stfuok.keys.AccessibleHelp.showNote(field, note.textProperty()) }
        playlistTarget = PlaylistTargetEditor(resources)
        notificationSettings = NotificationSettingsEditor(resources)
        playlistBox.children.setAll(playlistTarget)
        notificationBox.children.setAll(notificationSettings)
        showVariables()
        functions.replaceText(resources.getString("templates.scripting.functions.code"))
        csharpFunctions.replaceText(resources.getString("templates.scripting.csharpFunctions.code"))
        scriptingTabs.tabs.remove(csharpFunctionsTab)
    }

    private fun showVariables() {
        val parts = listOf<(ScriptVariable) -> String>({ it.name }, { it.meaning }, { it.example })
        variables.columns.zip(parts).forEach { (column, part) ->
            @Suppress("UNCHECKED_CAST")
            (column as javafx.scene.control.TableColumn<ScriptVariable, String>).setCellValueFactory { javafx.beans.property.SimpleStringProperty(part(it.value)) }
        }
        variables.items.setAll(
            ScriptVariable.NAMES.map { name ->
                ScriptVariable(name, resources.getString("templates.scripting.variable.$name.meaning"), resources.getString("templates.scripting.variable.$name.example"))
            },
        )
    }
    @FXML lateinit var plannedTab: Tab
    @FXML lateinit var plannedList: ListView<String>
    @FXML lateinit var plannedFields: VBox
    @FXML lateinit var scriptingTab: Tab
    @FXML lateinit var scriptingTabs: TabPane
    @FXML lateinit var csharpFunctionsTab: Tab
    @FXML lateinit var csharpFunctions: ScriptArea
    @FXML lateinit var jarsTab: Tab
    @FXML lateinit var addJarButton: Button
    @FXML lateinit var legacyCSharp: CheckBox
    @FXML lateinit var legacyCSharpNote: Label
    @FXML lateinit var legacyCSharpMessage: Label
    @FXML lateinit var extraJars: ScriptArea
    @FXML lateinit var preparationScript: ScriptArea
    @FXML lateinit var cleanupScript: ScriptArea

    private lateinit var model: TemplateEditModel
    private lateinit var files: Files
    private lateinit var ask: (String) -> String?
    private lateinit var confirm: (String) -> Boolean
    private val plannedTexts: ObservableList<String> = FXCollections.observableArrayList()
    private var reverting = false
    private var shownPlanned = -1

    fun bind(model: TemplateEditModel, files: Files, ask: (String) -> String?, confirm: (String) -> Boolean) {
        this.model = model
        this.files = files
        this.ask = ask
        this.confirm = confirm
        list.items = model.entries
        list.selectionModel.selectedIndexProperty().addListener { _, old, index -> switchTo(old.toInt(), index.toInt()) }
        model.selected.addListener { _, _, index -> if (list.selectionModel.selectedIndex != index.toInt()) sync { list.selectionModel.clearAndSelect(index.toInt()) } }
        listOf(upButton, downButton, removeButton, duplicateButton).forEach { it.disableProperty().bind(model.editable.not()) }
        editBox.disableProperty().bind(model.editable.not())
        listOf(name to model.name, title to model.title, description to model.description, tags to model.tags, thumbnail to model.thumbnail)
            .forEach { (field, text) -> field.textProperty().bindBidirectional(text) }
        titleCount.textProperty().bind(model.titleCount)
        descriptionCount.textProperty().bind(model.descriptionCount)
        tagsCount.textProperty().bind(model.tagsCount)
        category.items = model.categoryChoices
        follow(category, model.category)
        language.items = model.languageChoices
        follow(language, model.language)
        privacy.items.setAll(model.privacyChoices)
        follow(privacy, model.privacy)
        license.items.setAll(model.licenseChoices)
        follow(license, model.license)
        listOf(
            embeddable to model.embeddable, publicStats to model.publicStats, notifySubscribers to model.notifySubscribers,
            autoLevels to model.autoLevels, stabilize to model.stabilize, madeForKids to model.madeForKids, expertMode to model.expertMode,
            shouldPublishAt to model.shouldPublishAt,
        ).forEach { (box, value) -> box.selectedProperty().bindBidirectional(value) }
        shouldPublishAt.disableProperty().bind(model.publishAtEnabled.not())
        publishGroup.disableProperty().bind(model.shouldPublishAt.not())
        bindSlots()
        playlistTarget.bind(model.playlistTarget)
        notificationSettings.bind(model.notifications)
        showScripting(model.expertMode.get())
        model.expertMode.addListener { _, _, on -> showScripting(on) }
        preparationScript.bind(model.preparationScript)
        installCompletion(model)
        cleanupScript.bind(model.cleanupScript)
        extraJars.bind(model.extraJars)
        bindPlanned()
        bindLegacyCSharp(model.legacyCSharp)
    }

    /** CS6 P2, P6-P8: the box, its line and message, the C# functions tab and the assemblies' texts (DEC X12). */
    private fun bindLegacyCSharp(choice: LegacyCSharpChoice) {
        legacyCSharp.selectedProperty().bindBidirectional(choice.ticked)
        listOf(legacyCSharp, legacyCSharpNote).forEach { node ->
            node.visibleProperty().bind(choice.available)
            node.managedProperty().bind(choice.available)
        }
        legacyCSharpMessage.textProperty().bind(choice.message)
        legacyCSharpMessage.visibleProperty().bind(choice.message.isNotEmpty)
        legacyCSharpMessage.managedProperty().bind(choice.message.isNotEmpty)
        legacyCSharp.accessibleHelpProperty().bind(
            Bindings.concat(legacyCSharpNote.textProperty(), Bindings.`when`(choice.message.isEmpty).then("").otherwise(Bindings.concat(" ", choice.message))),
        )
        jarsTab.textProperty().bind(choice.jarsTitle)
        addJarButton.textProperty().bind(choice.addJarText)
        fun showFunctions(on: Boolean) {
            if (on && csharpFunctionsTab !in scriptingTabs.tabs) scriptingTabs.tabs.add(1, csharpFunctionsTab)
            if (!on) scriptingTabs.tabs.remove(csharpFunctionsTab)
        }
        showFunctions(choice.functionsShown.get())
        choice.functionsShown.addListener { _, _, on -> showFunctions(on) }
    }

    /** Old W6 "Veröffentlichungszeiten": a table with multiple selection, the weekday and time to add, the next date. */
    /** The completion popups of the editors (owner request, DEC X1, Q233-Q236), by editor. */
    val completions = mutableMapOf<javafx.scene.Node, CompletionPopup>()

    /** Scripts complete everywhere, the text fields only inside <<< ... >>>. */
    private fun installCompletion(model: TemplateEditModel) {
        val completion = ScriptCompletion()
        listOf(preparationScript, cleanupScript).forEach {
            completions[it] = CompletionPopup.install(CodeAreaTarget(it), completion, model::fieldNames, codeBlocksOnly = false)
        }
        listOf(title, description, tags).forEach {
            completions[it] = CompletionPopup.install(TextInputTarget(it), completion, model::fieldNames, codeBlocksOnly = true)
        }
    }

    private fun bindSlots() {
        slotTable.items = model.slots
        slotTable.selectionModel.selectionMode = SelectionMode.MULTIPLE
        slotDayColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.day) }
        slotTimeColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.time) }
        slotSkipColumn.setCellValueFactory { ReadOnlyStringWrapper(it.value.skip) }
        slotWeekday.items.setAll(model.weekdayChoices)
        slotWeekday.selectionModel.select(0)
        slotHour.valueFactory = SpinnerValueFactory.IntegerSpinnerValueFactory(0, 23, 0)
        slotMinute.valueFactory = SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0)
        nextUpload.valueProperty.bindBidirectional(model.nextUpload)
    }

    /** Runs [change] on the selected rows and selects the rows it gives back. */
    private fun onSelectedSlots(change: (List<Int>) -> List<Int>) {
        val chosen = change(slotTable.selectionModel.selectedIndices.toList())
        slotTable.selectionModel.clearSelection()
        chosen.forEach { slotTable.selectionModel.select(it) }
    }

    @FXML fun addSlot() = model.addSlot(slotWeekday.selectionModel.selectedIndex.coerceAtLeast(0), LocalTime.of(slotHour.value, slotMinute.value))

    @FXML fun slotUp() = onSelectedSlots { model.moveSlots(it, up = true) }

    @FXML fun slotDown() = onSelectedSlots { model.moveSlots(it, up = false) }

    @FXML fun plusDay() = onSelectedSlots { it.also { model.skip(it, 1) } }

    @FXML fun minusDay() = onSelectedSlots { it.also { model.skip(it, -1) } }

    @FXML fun plusWeek() = onSelectedSlots { it.also { model.skip(it, 7) } }

    @FXML fun minusWeek() = onSelectedSlots { it.also { model.skip(it, -7) } }

    @FXML fun removeSlots() = onSelectedSlots { model.removeSlots(it); emptyList() }

    @FXML fun clearSlots() = model.clearSlots()

    /** DEC Q171: leaving unsaved changes asks first; "no" keeps the template selected. */
    private fun switchTo(old: Int, index: Int) {
        if (reverting || index == model.selected.get()) return
        if (model.dirty.get() && !confirm(resources.getString("templates.question.unsaved"))) {
            sync { list.selectionModel.clearAndSelect(old) }
            return
        }
        model.select(index)
    }

    private fun sync(block: () -> Unit) {
        reverting = true
        try {
            block()
        } finally {
            reverting = false
        }
    }

    /** The scripting tab only in expert mode (old W6). */
    private fun showScripting(on: Boolean) {
        if (on && scriptingTab !in tabs.tabs) tabs.tabs += scriptingTab
        if (!on) tabs.tabs -= scriptingTab
    }

    /** A combo box shows the choice at the model's index and writes the chosen index back. */
    private fun follow(combo: ComboBox<String>, index: IntegerProperty) {
        combo.selectionModel.select(index.get())
        index.addListener { _, _, value -> if (combo.selectionModel.selectedIndex != value.toInt()) combo.selectionModel.select(value.toInt()) }
        combo.selectionModel.selectedIndexProperty().addListener { _, _, value -> if (value.toInt() >= 0) index.set(value.toInt()) }
    }

    /** DEC Q170: the planned videos with "alles ausgefüllt", and the fields of the selected one. */
    private fun bindPlanned() {
        plannedList.items = plannedTexts
        model.planned.addListener(ListChangeListener { showPlannedRows() })
        showPlannedRows()
        plannedList.selectionModel.selectedIndexProperty().addListener { _, _, index -> showPlannedFields(index.toInt()) }
        tabs.selectionModel.selectedItemProperty().addListener { _, _, tab -> if (tab == plannedTab) model.refreshPlannedFields() }
    }

    private fun showPlannedRows() {
        val selected = plannedList.selectionModel.selectedIndex
        plannedTexts.setAll(
            model.planned.map { resources.getString(if (it.complete) "templates.planned.rowComplete" else "templates.planned.row").replace("{0}", it.name) },
        )
        if (selected in plannedTexts.indices) plannedList.selectionModel.select(selected) else showPlannedFields(-1)
    }

    private fun showPlannedFields(index: Int) {
        if (index == shownPlanned && index >= 0) return
        shownPlanned = index
        plannedFields.children.clear()
        model.plannedFields(index).forEach { field ->
            val editor: TextInputControl = if (field.multiLine) TextArea(field.value).apply { prefRowCount = 4 } else TextField(field.value)
            editor.textProperty().addListener { _, _, value -> model.setPlannedField(index, field.name, value) }
            plannedFields.children += listOf(Label(field.name), editor)
        }
    }

    private val window get() = list.scene?.window

    @FXML fun addTemplate() = model.add(ask(resources.getString("templates.question.newName")))

    @FXML fun duplicate() = model.duplicate()

    @FXML fun moveUp() = model.moveUp()

    @FXML fun moveDown() = model.moveDown()

    @FXML fun remove() = model.remove()

    /** "x" asks first (DEC Q178). */
    @FXML fun removeAll() {
        if (confirm(resources.getString("templates.question.removeAll"))) model.removeAll()
    }

    @FXML fun save() = model.save()

    @FXML fun discard() = model.discard()

    @FXML fun chooseThumbnail() {
        files.choose(window, resources.getString("templates.choose.thumbnail"), model.thumbnail.get(), null)?.let(model.thumbnail::set)
    }

    /** "JAR hinzufügen..." (DEC Q173), "Assembly hinzufügen..." with Legacy C# Support (CS6 P8): appends the chosen file. */
    @FXML fun addJar() {
        val choice = model.legacyCSharp
        val chosen = files.choose(window, choice.chooserTitle.get(), null, choice.chooserFilter.get()) ?: return
        val text = model.extraJars.get()
        model.extraJars.set(if (text.isEmpty() || text.endsWith("\n")) text + chosen else "$text\n$chosen")
    }

    @FXML fun addPlanned() = model.addPlanned(ask(resources.getString("templates.question.plannedName")))

    @FXML fun removePlanned() = model.removePlanned(plannedList.selectionModel.selectedIndex)

    @FXML fun clearPlanned() = model.clearPlanned()
}

/** A value every script has (DEC Q258), shown in the expert mode's table. */
data class ScriptVariable(val name: String, val meaning: String, val example: String) {
    companion object {
        val NAMES = listOf("file", "filename", "fileext", "filenameext", "folder", "foldername", "template")
    }
}
