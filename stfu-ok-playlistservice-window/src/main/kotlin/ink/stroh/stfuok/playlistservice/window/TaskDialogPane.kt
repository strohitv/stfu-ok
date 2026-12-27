package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.keys.AccessibleViews
import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.DatePicker
import javafx.scene.control.Label
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import javafx.util.StringConverter
import java.time.LocalTime

/** PS7a P7 (DEC Q287): the content of the task dialog for [model]; [close] closes its window. */
class TaskDialogPane(private val model: TaskDialogModel, texts: WindowTexts, var close: () -> Unit = {}) : VBox() {
    @FXML lateinit var channel: ComboBox<ChannelJson>
    @FXML lateinit var video: TextField
    @FXML lateinit var playlist: ComboBox<PlaylistJson>
    @FXML lateinit var playlistError: Label
    @FXML lateinit var immediately: CheckBox
    @FXML lateinit var date: DatePicker
    @FXML lateinit var hour: Spinner<Int>
    @FXML lateinit var minute: Spinner<Int>
    @FXML lateinit var error: Label
    @FXML lateinit var save: Button
    @FXML lateinit var cancel: Button

    init {
        FXMLLoader(TaskDialogPane::class.java.getResource("/ui/playlistservice/playlistservice-task-dialog.fxml"), texts.bundle).apply {
            setRoot(this@TaskDialogPane)
            setController(this@TaskDialogPane)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        channel.items.setAll(model.channels)
        channel.converter = converter({ it.title }) { null }
        channel.valueProperty().bindBidirectional(model.channel)
        channel.isDisable = !model.channelChangeable
        video.textProperty().bindBidirectional(model.video)
        playlist.items = model.playlists
        // A typed text that is no shown title is a link or id: the model sends it as typed.
        playlist.converter = converter({ it.title }) { text -> model.playlists.firstOrNull { it.title == text } }
        model.playlistChoice.get()?.let { playlist.value = it } ?: run { playlist.editor.text = model.playlistText.get() }
        playlist.valueProperty().addListener { _, _, chosen -> model.playlistChoice.set(chosen) }
        playlist.editor.textProperty().addListener { _, _, text ->
            if (model.playlists.none { it.title == text }) model.playlistChoice.set(null)
            model.playlistText.set(text)
        }
        playlistError.textProperty().bind(model.playlistError)
        // AC3 P7: the error under the playlist is its help.
        ink.stroh.stfuok.keys.AccessibleHelp.showNote(playlist, playlistError.textProperty())
        hour.valueFactory = IntegerSpinnerValueFactory(0, 23, 0)
        minute.valueFactory = IntegerSpinnerValueFactory(0, 59, 0)
        model.time.get()?.let {
            date.value = it.toLocalDate()
            hour.valueFactory.value = it.hour
            minute.valueFactory.value = it.minute
        }
        immediately.selectedProperty().bindBidirectional(model.immediately)
        listOf(date, hour, minute).forEach { it.disableProperty().bind(immediately.selectedProperty()) }
        date.valueProperty().addListener { _ -> readTime() }
        hour.valueProperty().addListener { _ -> readTime() }
        minute.valueProperty().addListener { _ -> readTime() }
        error.textProperty().bind(model.error)
    }

    private fun readTime() {
        model.time.set(date.value?.atTime(LocalTime.of(hour.value, minute.value)))
    }

    @FXML
    fun save() = model.save()

    @FXML
    fun cancel() = close()

    private fun <T> converter(show: (T) -> String, read: (String) -> T?) = object : StringConverter<T>() {
        override fun toString(value: T?) = value?.let(show).orEmpty()

        override fun fromString(text: String?) = text?.let(read)
    }
}
