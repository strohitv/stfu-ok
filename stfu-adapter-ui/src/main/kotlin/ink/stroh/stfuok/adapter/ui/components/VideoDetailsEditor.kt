package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiBundle
import ink.stroh.stfuok.keys.AccessibleViews
import javafx.beans.property.IntegerProperty
import javafx.collections.ObservableList
import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TextArea
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * The video details editor (old C3 EditVideoGrid, DEC Q221): an fx:root component from video-details-editor.fxml
 * showing a [VideoDetailsModel]; the notification and playlist editors of F7 fill their tabs. Presentation only.
 */
class VideoDetailsEditor(
    private val bundle: ResourceBundle,
    private val images: ImageFiles = FxImageFiles(),
) : VBox() {
    /** For FXML and Scene Builder: the app's bundle. */
    constructor() : this(UiBundle.current)

    @FXML lateinit var tabs: TabPane
    @FXML lateinit var title: TextField
    @FXML lateinit var titleCount: Label
    @FXML lateinit var description: TextArea
    @FXML lateinit var descriptionCount: Label
    @FXML lateinit var tags: TextField
    @FXML lateinit var tagsCount: Label
    @FXML lateinit var thumbnail: TextField
    @FXML lateinit var chooseThumbnail: Button
    @FXML lateinit var privacy: ComboBox<String>
    @FXML lateinit var publishAtOn: CheckBox
    @FXML lateinit var publishAt: DateTimeField
    @FXML lateinit var category: ComboBox<String>
    @FXML lateinit var language: ComboBox<String>
    @FXML lateinit var license: ComboBox<String>
    @FXML lateinit var embeddable: CheckBox
    @FXML lateinit var publicStats: CheckBox
    @FXML lateinit var madeForKids: CheckBox
    @FXML lateinit var notifySubscribers: CheckBox
    @FXML lateinit var autoLevels: CheckBox
    @FXML lateinit var stabilize: CheckBox
    @FXML lateinit var notificationsTab: Tab
    @FXML lateinit var playlistsTab: Tab

    /** The F7 editors in their tabs, made with this component's bundle. */
    val notifications = NotificationSettingsEditor(bundle)
    val playlist = PlaylistTargetEditor(bundle)

    init {
        FXMLLoader(VideoDetailsEditor::class.java.getResource("/ui/components/video-details-editor.fxml"), bundle).apply {
            setRoot(this@VideoDetailsEditor)
            setController(this@VideoDetailsEditor)
            load()
        }
        // AC3 P4, P5: labels tied to their fields, tooltips read as help.
        AccessibleViews.prepare(this)
        // AC3 P7: the count and error under a field are its help.
        listOf(title to titleCount, description to descriptionCount, tags to tagsCount)
            .forEach { (field, note) -> ink.stroh.stfuok.keys.AccessibleHelp.showNote(field, note.textProperty()) }
        notificationsTab.content = notifications
        playlistsTab.content = playlist
    }

    fun bind(model: VideoDetailsModel) {
        title.textProperty().bindBidirectional(model.title)
        titleCount.textProperty().bind(model.titleCount)
        description.textProperty().bindBidirectional(model.description)
        descriptionCount.textProperty().bind(model.descriptionCount)
        tags.textProperty().bindBidirectional(model.tags)
        tagsCount.textProperty().bind(model.tagsCount)
        thumbnail.textProperty().bindBidirectional(model.thumbnail)
        choice(privacy, model.privacyChoices.let { javafx.collections.FXCollections.observableArrayList(it) }, model.privacy)
        publishAtOn.selectedProperty().bindBidirectional(model.publishAtOn)
        publishAtOn.disableProperty().bind(model.publishAtEnabled.not())
        publishAt.valueProperty.bindBidirectional(model.publishAt)
        publishAt.disableProperty().bind(model.publishAtOn.not())
        choice(category, model.categoryChoices, model.category)
        choice(language, model.languageChoices, model.language)
        choice(license, javafx.collections.FXCollections.observableArrayList(model.licenseChoices), model.license)
        embeddable.selectedProperty().bindBidirectional(model.embeddable)
        publicStats.selectedProperty().bindBidirectional(model.publicStats)
        madeForKids.selectedProperty().bindBidirectional(model.madeForKids)
        listOf(notifySubscribers to model.notifySubscribers, autoLevels to model.autoLevels, stabilize to model.stabilize).forEach { (box, value) ->
            box.selectedProperty().bindBidirectional(value)
            box.visibleProperty().bind(model.newUpload)
            box.managedProperty().bind(model.newUpload)
        }
        chooseThumbnail.setOnAction { chooseThumbnail() }
        notifications.bind(model.notifications)
        playlist.bind(model.playlist)
    }

    /** "[...]": an image, starting at the current one; cancelling keeps it (DEC Q222). */
    private fun chooseThumbnail() {
        val filters = listOf(bundle.getString("videoDetails.thumbnail.images"), bundle.getString("videoDetails.thumbnail.allFiles"))
        images.choose(scene?.window, bundle.getString("videoDetails.thumbnail.title"), filters, thumbnail.text)?.let { thumbnail.text = it }
    }

    /** A combo whose selected index follows [index] both ways; -1 shows nothing chosen. */
    private fun choice(box: ComboBox<String>, items: ObservableList<String>, index: IntegerProperty) {
        box.items = items
        box.selectionModel.select(index.get())
        index.addListener { _, _, value -> if (box.selectionModel.selectedIndex != value.toInt()) box.selectionModel.select(value.toInt()) }
        box.selectionModel.selectedIndexProperty().addListener { _, _, value -> if (value.toInt() >= 0) index.set(value.toInt()) }
    }
}
