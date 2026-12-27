package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.keys.AccessibleViews
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.ComboBox
import javafx.scene.control.DatePicker
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.TabPane
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.control.TextField
import javafx.scene.layout.BorderPane
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.LocalDate
import ink.stroh.stfuok.keys.MenuEntries
import ink.stroh.stfuok.keys.Questions
import ink.stroh.stfuok.keys.WindowKeys
import java.util.Locale

/** A choice of a filter or setting: [value] for the model, [label] for the user. */
data class Choice<T>(val value: T, val label: String) {
    override fun toString() = label
}

/**
 * PS7a P1 (DEC Q272, Q287): the window of the playlist service, one fx:root component that stfu-ok and the control
 * program show. It talks to the service only through the client of [context]; client calls run one after another
 * (P6). [ask], [tell] and [showDialog] are seams for tests; by default they show JavaFX dialogs.
 */
class PlaylistServiceWindow(private val context: WindowContext) : BorderPane() {
    @FXML lateinit var statusAddress: Label
    @FXML lateinit var statusVersion: Label
    @FXML lateinit var statusState: Label
    @FXML lateinit var reconnect: Button
    @FXML lateinit var openSettings: Button
    @FXML lateinit var tabs: TabPane
    @FXML lateinit var menuBar: javafx.scene.control.MenuBar
    @FXML lateinit var channels: ListView<ChannelRow>
    @FXML lateinit var link: Button
    @FXML lateinit var unlink: Button
    @FXML lateinit var channelFilter: ComboBox<Choice<Long?>>
    @FXML lateinit var stateFilter: ComboBox<Choice<String?>>
    @FXML lateinit var textFilter: TextField
    @FXML lateinit var fromFilter: DatePicker
    @FXML lateinit var toFilter: DatePicker
    @FXML lateinit var refresh: Button
    @FXML lateinit var tasks: TableView<TaskRow>
    @FXML lateinit var videoColumn: TableColumn<TaskRow, String>
    @FXML lateinit var playlistColumn: TableColumn<TaskRow, String>
    @FXML lateinit var timeColumn: TableColumn<TaskRow, String>
    @FXML lateinit var stateColumn: TableColumn<TaskRow, String>
    @FXML lateinit var attemptsColumn: TableColumn<TaskRow, String>
    @FXML lateinit var errorColumn: TableColumn<TaskRow, String>
    @FXML lateinit var newTask: Button
    @FXML lateinit var editTask: Button
    @FXML lateinit var deleteTask: Button
    @FXML lateinit var retryTask: Button
    @FXML lateinit var deleteAllTasks: Button
    @FXML lateinit var logLevel: ComboBox<String>
    @FXML lateinit var logLevelHint: Label
    @FXML lateinit var setupQuestion: ComboBox<Choice<String>>
    @FXML lateinit var setupQuestionHint: Label
    @FXML lateinit var saveSettings: Button
    @FXML lateinit var renewKey: Button

    /** Asks a yes/no question; its questions are hard to undo, so "Nein" is the answer on Enter and Esc (DEC Q341 a). */
    var ask: (String) -> Boolean = { question -> question(question).ask() }

    /** The question [ask] shows by default. */
    fun question(text: String): Questions.Question =
        Questions.yesNo(Alert.AlertType.CONFIRMATION, texts.text("window.question"), text, texts.text("window.yes"), texts.text("window.no"))

    /** Shows a message. */
    var tell: (String) -> Unit = { message ->
        Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK).apply { headerText = null; title = texts.text("window.message") }.showAndWait()
    }

    /** Shows [content] in a modal window titled [title] and answers how to close it. */
    var showDialog: (title: String, content: Parent) -> (() -> Unit) = { title, content ->
        val stage = Stage().apply {
            this.title = title
            initModality(Modality.WINDOW_MODAL)
            scene?.window?.let(::initOwner)
            this@PlaylistServiceWindow.scene?.window?.let(::initOwner)
            scene = Scene(content)
            WindowKeys.install(scene, locale)
            show()
        }
        stage::close
    }

    private var texts = WindowTexts(context.locale)
    private val worker = SerialExecutor(context.worker)
    lateinit var connection: ConnectionModel
        private set
    lateinit var channelsModel: ChannelsModel
        private set
    lateinit var tasksModel: TasksModel
        private set
    lateinit var settingsModel: SettingsModel
        private set
    private var closeSignIn: () -> Unit = {}

    init {
        build(context.locale)
        // KB3 part D: the keys written in the view, in the window's scene (stfu-ok's stage or the control program).
        sceneProperty().addListener { _, _, scene -> scene?.let { WindowKeys.install(it, locale) } }
    }

    private var locale = context.locale

    /** Shows the window's content: connects, then reads channels, tasks and settings (P6). */
    fun open() {
        connection.connect()
        channelsModel.load()
        tasksModel.shown()
        settingsModel.load()
    }

    /** The window is hidden or closed: the refresh stops. */
    fun close() = tasksModel.close()

    /** DEC X5, F16: every text in [locale], keeping the chosen tab and the filters; the lists are read again. */
    fun switchLanguage(locale: Locale) {
        val tab = tabs.selectionModel.selectedIndex
        val filters = listOf(tasksModel.channelFilter.get(), tasksModel.stateFilter.get(), tasksModel.textFilter.get(), tasksModel.fromFilter.get(), tasksModel.toFilter.get())
        close()
        build(locale)
        this.locale = locale
        scene?.let { WindowKeys.install(it, locale) }
        tasksModel.channelFilter.set(filters[0] as Long?)
        tasksModel.stateFilter.set(filters[1] as String?)
        tasksModel.textFilter.set(filters[2] as String?)
        tasksModel.fromFilter.set(filters[3] as LocalDate?)
        tasksModel.toFilter.set(filters[4] as LocalDate?)
        selectFilters()
        tabs.selectionModel.select(tab)
        open()
    }

    private fun build(locale: Locale) {
        texts = WindowTexts(locale)
        FXMLLoader(PlaylistServiceWindow::class.java.getResource("/ui/playlistservice/playlistservice-window.fxml"), texts.bundle).apply {
            setRoot(this@PlaylistServiceWindow)
            setController(this@PlaylistServiceWindow)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        MenuEntries.wire(menuBar, this, locale)
        connection = ConnectionModel(context.client, context.address, texts, worker, context.fx, context.openSettings)
        channelsModel = ChannelsModel(context.client, texts, worker, context.fx, connection, context.browser, context.waiter)
        tasksModel = TasksModel(context.client, texts, worker, context.fx, connection, context.zone, context.ticker)
        settingsModel = SettingsModel(context.client, texts, worker, context.fx, connection, context.onAccessKeyRenewed)
        bindStatus()
        bindChannels()
        bindTasks()
        bindSettings()
    }

    private fun bindStatus() {
        statusAddress.text = connection.address
        statusVersion.textProperty().bind(connection.version)
        statusState.textProperty().bind(connection.state)
        openSettings.isVisible = connection.canOpenSettings
        openSettings.isManaged = connection.canOpenSettings
    }

    private fun bindChannels() {
        channels.items = channelsModel.rows
        channels.setCellFactory { javafx.scene.control.cell.TextFieldListCell(converter { it.text }) }
        channelsModel.confirm = { ask(it) }
        channelsModel.onError = { tell(it) }
        channelsModel.onChannelsChanged = { tasksModel.load() }
        channelsModel.onSignInStarted = { session ->
            val pane = SignInPane(session, texts, context.browser)
            closeSignIn = showDialog(texts.text("signIn.title"), pane)
            pane.close = closeSignIn
        }
        channelsModel.onSignInFinished = { closeSignIn() }
        channelsModel.rows.addListener(javafx.collections.ListChangeListener { fillChannelFilter() })
        unlink.disableProperty().bind(channels.selectionModel.selectedItemProperty().isNull.or(connection.connected.not()))
        link.disableProperty().bind(connection.connected.not())
    }

    private fun bindTasks() {
        tasks.items = tasksModel.rows
        listOf(videoColumn to TaskRow::video, playlistColumn to TaskRow::playlist, timeColumn to TaskRow::time, stateColumn to TaskRow::state,
            attemptsColumn to TaskRow::attempts, errorColumn to TaskRow::lastError).forEach { (column, cell) ->
            column.setCellValueFactory { ReadOnlyStringWrapper(cell(it.value)) }
        }
        tasksModel.confirm = { ask(it) }
        tasksModel.onError = { tell(it) }
        stateFilter.items.setAll(
            Choice(null, texts.text("tasks.filter.all")),
            *listOf("OPEN", "DONE", "FAILED").map { Choice<String?>(it, texts.text("task.state.$it")) }.toTypedArray(),
        )
        fillChannelFilter()
        selectFilters()
        channelFilter.valueProperty().addListener { _, _, chosen -> tasksModel.channelFilter.set(chosen?.value); updateActions(); tasksModel.load() }
        stateFilter.valueProperty().addListener { _, _, chosen -> tasksModel.stateFilter.set(chosen?.value); tasksModel.load() }
        textFilter.textProperty().bindBidirectional(tasksModel.textFilter)
        fromFilter.valueProperty().bindBidirectional(tasksModel.fromFilter)
        toFilter.valueProperty().bindBidirectional(tasksModel.toFilter)
        tasks.selectionModel.selectedItemProperty().addListener { _ -> updateActions() }
        connection.connected.addListener { _ -> updateActions() }
        updateActions()
    }

    private fun fillChannelFilter() {
        val chosen = tasksModel.channelFilter.get()
        channelFilter.items.setAll(listOf(Choice<Long?>(null, texts.text("tasks.filter.allChannels"))) + channelsModel.rows.map { Choice<Long?>(it.channel.id, it.channel.title) })
        channelFilter.value = channelFilter.items.firstOrNull { it.value == chosen } ?: channelFilter.items.first()
    }

    private fun selectFilters() {
        channelFilter.value = channelFilter.items.firstOrNull { it.value == tasksModel.channelFilter.get() } ?: channelFilter.items.first()
        stateFilter.value = stateFilter.items.firstOrNull { it.value == tasksModel.stateFilter.get() } ?: stateFilter.items.first()
    }

    private fun updateActions() {
        val actions = tasksModel.actions(tasks.selectionModel.selectedItem)
        newTask.isDisable = !actions.new
        editTask.isDisable = !actions.edit
        deleteTask.isDisable = !actions.delete
        retryTask.isDisable = !actions.retry
        deleteAllTasks.isDisable = !actions.deleteAll
    }

    private fun bindSettings() {
        logLevel.items.setAll("TRACE", "DEBUG", "INFO", "WARN", "ERROR")
        logLevel.valueProperty().bindBidirectional(settingsModel.logLevel)
        setupQuestion.items.setAll(listOf("ASK", "NEVER").map { Choice(it, texts.text("settings.setupQuestion.$it")) })
        settingsModel.setupQuestion.addListener { _, _, value -> setupQuestion.value = setupQuestion.items.firstOrNull { it.value == value } }
        setupQuestion.valueProperty().addListener { _, _, chosen -> chosen?.let { settingsModel.setupQuestion.set(it.value) } }
        logLevelHint.textProperty().bind(settingsModel.logLevelHint)
        setupQuestionHint.textProperty().bind(settingsModel.setupQuestionHint)
        settingsModel.confirm = { ask(it) }
        settingsModel.onError = { tell(it) }
        settingsModel.onInfo = { tell(it) }
        listOf(saveSettings, renewKey).forEach { it.disableProperty().bind(connection.connected.not()) }
    }

    private fun openTaskDialog(editing: TaskRow?) {
        val model = TaskDialogModel(context.client, texts, worker, context.fx, connection, context.zone, channelsModel.rows.map { it.channel }, editing)
        val pane = TaskDialogPane(model, texts)
        val close = showDialog(texts.text(if (editing == null) "taskDialog.newTitle" else "taskDialog.editTitle"), pane)
        pane.close = close
        model.onSaved = {
            close()
            tasksModel.load()
        }
        model.onConflict = { tasksModel.load() }
    }

    @FXML fun reconnect() = open()

    @FXML fun openSettings() = connection.openSettings()

    @FXML fun link() = channelsModel.startLink()

    @FXML fun unlink() {
        channels.selectionModel.selectedItem?.let(channelsModel::unlink)
    }

    @FXML fun refresh() = tasksModel.load()

    @FXML fun newTask() = openTaskDialog(null)

    @FXML fun editTask() {
        tasks.selectionModel.selectedItem?.let(::openTaskDialog)
    }

    @FXML fun deleteTask() {
        tasks.selectionModel.selectedItem?.let(tasksModel::delete)
    }

    @FXML fun retryTask() {
        tasks.selectionModel.selectedItem?.let(tasksModel::retry)
    }

    @FXML fun deleteAllTasks() {
        channelFilter.value?.let { tasksModel.deleteAll(it.label) }
    }

    @FXML fun saveSettings() = settingsModel.save()

    @FXML fun renewKey() = settingsModel.renewAccessKey()

    private fun <T> converter(show: (T) -> String) = object : javafx.util.StringConverter<T>() {
        override fun toString(value: T?) = value?.let(show).orEmpty()

        override fun fromString(text: String?): T? = null
    }
}
