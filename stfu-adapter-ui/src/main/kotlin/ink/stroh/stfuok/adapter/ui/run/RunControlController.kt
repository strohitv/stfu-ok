package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.starttimes.StartChoices
import ink.stroh.stfuok.core.domain.EndAction
import javafx.fxml.FXML
import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.MenuItem
import javafx.scene.control.RadioMenuItem
import javafx.scene.control.SplitMenuButton
import javafx.scene.control.ToggleGroup
import javafx.scene.layout.HBox
import javafx.stage.Window
import javafx.util.StringConverter
import java.util.ResourceBundle

/**
 * Controller of run-control.fxml (old W1, DEC Q205-Q214, U1-U6), a Spring prototype. [startTimes] opens the
 * start-times dialog ("Erweitert..."), [processes] the dialog "Prozesse wählen"; refusals go to [showError] (by default
 * a warning dialog). Follows the events until the view leaves its scene.
 */
class RunControlController(
    private val model: RunControlModel,
    private val startTimes: (Window?, (StartChoices) -> Unit) -> Unit,
    private val processes: (Window?, Set<Long>, (Set<Long>) -> Unit) -> Unit,
    private val showError: ((String) -> Unit)? = null,
    private val addVideos: (Window?) -> Unit = {},
    private val confirm: ((String, String) -> Boolean)? = null,
) {
    @FXML lateinit var resources: ResourceBundle
    @FXML lateinit var autoUploaderText: Label
    @FXML lateinit var queueText: Label
    @FXML lateinit var startAutoUploaderButton: Button
    @FXML lateinit var advancedButton: Button
    @FXML lateinit var stopAutoUploaderButton: Button
    @FXML lateinit var startQueueButton: Button
    @FXML lateinit var addVideosButton: Button
    @FXML lateinit var clearQueueButton: Button
    @FXML lateinit var stopQueueButton: SplitMenuButton
    @FXML lateinit var finishItem: MenuItem
    @FXML lateinit var allButton: Button
    @FXML lateinit var endActionBox: ComboBox<EndAction>
    @FXML lateinit var waitForProgramsBox: CheckBox
    @FXML lateinit var programsButton: Button
    @FXML lateinit var shutdownRow: HBox
    @FXML lateinit var shutdownText: Label
    @FXML lateinit var cancelShutdownButton: Button

    @FXML
    fun initialize() {
        autoUploaderText.textProperty().bind(model.autoUploaderText)
        queueText.textProperty().bind(model.queueText)
        allButton.textProperty().bind(model.allText)
        startAutoUploaderButton.disableProperty().bind(model.canStartAutoUploader.not())
        advancedButton.disableProperty().bind(model.canStartAutoUploader.not())
        stopAutoUploaderButton.disableProperty().bind(model.canStopAutoUploader.not())
        startQueueButton.disableProperty().bind(model.canStartQueue.not())
        stopQueueButton.disableProperty().bind(model.canStopQueue.not())
        finishItem.disableProperty().bind(model.canFinish.not())
        allButton.disableProperty().bind(model.canAll.not())
        // DEC Q257: start and stop are shown one at a time; a running AutoUploader shows only "Stoppen".
        showOnly(model.canStopAutoUploader.not(), startAutoUploaderButton, advancedButton)
        showOnly(model.canStopAutoUploader, stopAutoUploaderButton)
        showOnly(model.canStopQueue.not(), startQueueButton)
        showOnly(model.canStopQueue, stopQueueButton)
        endActionBox.converter = object : StringConverter<EndAction>() {
            override fun toString(action: EndAction?) = action?.let(model::endActionName).orEmpty()
            override fun fromString(text: String?) = model.endActions.firstOrNull { model.endActionName(it) == text }
        }
        endActionBox.items.setAll(model.endActions)
        endActionBox.valueProperty().bindBidirectional(model.endAction)
        waitForProgramsBox.disableProperty().bind(model.canWaitForPrograms.not())
        shutdownRow.visibleProperty().bind(model.shutdownPending)
        shutdownRow.managedProperty().bind(shutdownRow.visibleProperty())
        shutdownText.textProperty().bind(model.shutdownText)
        startAutoUploaderButton.setOnAction { model.startAutoUploader() }
        advancedButton.setOnAction { startWithTimes() }
        stopAutoUploaderButton.setOnAction { model.stopAutoUploader() }
        startQueueButton.setOnAction { model.startQueue() }
        stopQueueButton.setOnAction { model.stopQueue() }
        finishItem.setOnAction { model.finishThenStop() }
        allButton.setOnAction { model.all() }
        addVideosButton.disableProperty().bind(model.signedIn.not())
        addVideosButton.setOnAction { openAddVideos() }
        clearQueueButton.disableProperty().bind(model.signedIn.not())
        clearQueueButton.setOnAction { askToClearQueue() }
        waitForProgramsBox.selectedProperty().bindBidirectional(model.waitForPrograms)
        programsButton.disableProperty().bind(model.waitForPrograms.not())
        waitForProgramsBox.setOnAction { if (waitForProgramsBox.isSelected) choosePrograms() }
        programsButton.setOnAction { choosePrograms() }
        cancelShutdownButton.setOnAction { model.cancelShutdown() }
        model.onError = showError ?: ::warn
        allButton.sceneProperty().addListener { _, _, scene -> if (scene == null) model.stop() }
        model.start()
    }

    /** KB2 P2, P4: the main window's Uploads entries call what the buttons call; a start/stop pair is one entry. */
    fun attach(menu: UploadsMenu) {
        menu.addVideos.disableProperty().bind(addVideosButton.disableProperty())
        menu.addVideos.setOnAction { openAddVideos() }
        menu.clearQueue.disableProperty().bind(clearQueueButton.disableProperty())
        menu.clearQueue.setOnAction { askToClearQueue() }
        menu.queue.textProperty().bind(toggleText(model.canStopQueue, "run.queue.stop", "run.queue.start"))
        menu.queue.disableProperty().bind(model.canStartQueue.or(model.canStopQueue).not())
        menu.queue.setOnAction { if (model.canStopQueue.get()) model.stopQueue() else model.startQueue() }
        menu.finish.disableProperty().bind(finishItem.disableProperty())
        menu.finish.setOnAction { model.finishThenStop() }
        menu.autoUploader.textProperty().bind(toggleText(model.canStopAutoUploader, "run.autoUploader.stop", "run.autoUploader.start"))
        menu.autoUploader.disableProperty().bind(model.canStartAutoUploader.or(model.canStopAutoUploader).not())
        menu.autoUploader.setOnAction { if (model.canStopAutoUploader.get()) model.stopAutoUploader() else model.startAutoUploader() }
        menu.startTimes.disableProperty().bind(advancedButton.disableProperty())
        menu.startTimes.setOnAction { startWithTimes() }
        menu.all.textProperty().bind(model.allText)
        menu.all.disableProperty().bind(allButton.disableProperty())
        menu.all.setOnAction { model.all() }
        menu.waitForPrograms.selectedProperty().bindBidirectional(model.waitForPrograms)
        menu.waitForPrograms.disableProperty().bind(waitForProgramsBox.disableProperty())
        menu.waitForPrograms.setOnAction { if (menu.waitForPrograms.isSelected) choosePrograms() }
        menu.programs.disableProperty().bind(programsButton.disableProperty())
        menu.programs.setOnAction { choosePrograms() }
        menu.cancelShutdown.disableProperty().bind(model.shutdownPending.not())
        menu.cancelShutdown.setOnAction { model.cancelShutdown() }
        val ends = ToggleGroup()
        menu.endAction.items.setAll(
            model.endActions.map { action ->
                RadioMenuItem(model.endActionName(action)).apply {
                    toggleGroup = ends
                    userData = action
                    setOnAction { model.endAction.set(action) }
                }
            },
        )
        val choose = { action: EndAction? -> ends.toggles.forEach { it.isSelected = it.userData == action } }
        choose(model.endAction.get())
        model.endAction.addListener { _, _, action -> choose(action) }
    }

    private fun toggleText(stops: javafx.beans.value.ObservableBooleanValue, stop: String, start: String) =
        javafx.beans.binding.Bindings.`when`(stops).then(resources.getString(stop)).otherwise(resources.getString(start))

    /** "Erweitert..." / "AutoUploader mit Startzeiten...": the start-times dialog, then the start with its choices. */
    private fun startWithTimes() = startTimes(window()) { model.startAutoUploader(it) }

    private fun openAddVideos() = addVideos(window())

    /** "x" / "Warteschlange leeren...": asks first (DEC Q216, W2). */
    private fun askToClearQueue() {
        val ask = confirm ?: ::ask
        if (ask(resources.getString("run.queue.clear.title"), resources.getString("run.queue.clear.question"))) model.clearQueue()
    }

    /** By default a warning dialog with "Ja" and "Nein" (old W1). */
    private fun ask(title: String, text: String): Boolean {
        val yes = ButtonType(resources.getString("run.queue.clear.yes"), ButtonBar.ButtonData.YES)
        val no = ButtonType(resources.getString("run.queue.clear.no"), ButtonBar.ButtonData.NO)
        return Alert(Alert.AlertType.WARNING, text, yes, no).apply {
            this.title = title
            headerText = null
        }.showAndWait().orElse(no) == yes
    }

    /** By default a warning dialog titled like the queue group. */
    private fun warn(text: String) = Alert(Alert.AlertType.WARNING, text, ButtonType.OK).apply {
        title = resources.getString("run.queue.title")
        headerText = null
    }.show()

    /** "Prozesse wählen" with the programs chosen so far (old W10). */
    private fun choosePrograms() = processes(window(), model.programs) { model.choosePrograms(it) }

    private fun window(): Window? = allButton.scene?.window

    private fun showOnly(condition: javafx.beans.value.ObservableBooleanValue, vararg nodes: javafx.scene.Node) = nodes.forEach { node ->
        node.visibleProperty().bind(condition)
        node.managedProperty().bind(condition)
    }
}
