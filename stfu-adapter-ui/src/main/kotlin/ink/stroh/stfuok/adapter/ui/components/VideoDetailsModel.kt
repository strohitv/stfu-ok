package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.VideoLanguage
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The video details editor (old C3 EditVideoGrid, DEC Q221) of the add-videos and edit-video dialogs: the details of
 * one video, its notification settings and its playlist. The dialogs fill it and read the edited values back.
 * JavaFX thread only.
 */
class VideoDetailsModel(messages: UiMessages, private val zone: ZoneId) {
    val title: StringProperty = SimpleStringProperty("")
    val description: StringProperty = SimpleStringProperty("")

    /** The tags joined with "," (old C3). */
    val tags: StringProperty = SimpleStringProperty("")
    val thumbnail: StringProperty = SimpleStringProperty("")

    /** Öffentlich, Nicht sichtbar, Privat as in the templates window (DEC Q221); -1 none. */
    val privacyChoices: List<String> = PRIVACIES.map { messages.text("templates.privacy.${it.name}") }
    val privacy: IntegerProperty = SimpleIntegerProperty(-1)

    /** "Video geplant veröffentlichen" and its date in the system zone. */
    val publishAtOn: BooleanProperty = SimpleBooleanProperty(false)
    val publishAt: ObjectProperty<LocalDateTime?> = SimpleObjectProperty(null)

    val categoryChoices: ObservableList<String> = FXCollections.observableArrayList()
    val category: IntegerProperty = SimpleIntegerProperty(-1)
    val languageChoices: ObservableList<String> = FXCollections.observableArrayList()
    val language: IntegerProperty = SimpleIntegerProperty(-1)
    val licenseChoices: List<String> = License.entries.map { messages.text("templates.license.${it.name}") }
    val license: IntegerProperty = SimpleIntegerProperty(-1)

    val embeddable: BooleanProperty = SimpleBooleanProperty(false)
    val publicStats: BooleanProperty = SimpleBooleanProperty(false)
    val notifySubscribers: BooleanProperty = SimpleBooleanProperty(false)
    val autoLevels: BooleanProperty = SimpleBooleanProperty(false)
    val stabilize: BooleanProperty = SimpleBooleanProperty(false)
    val madeForKids: BooleanProperty = SimpleBooleanProperty(false)

    val notifications = NotificationSettingsModel(messages)
    val playlist = PlaylistTargetModel(messages)

    private var categories: List<VideoCategory> = emptyList()
    private var languages: List<VideoLanguage> = emptyList()

    /** What was filled: fields left at "nothing chosen" keep its value (like the templates window). */
    private var stored = VideoDetails()

    fun fill(
        details: VideoDetails,
        notifications: NotificationSettings,
        categories: List<VideoCategory>,
        languages: List<VideoLanguage>,
        playlists: List<PlaylistChoice>,
        mailLogin: Boolean,
        newUpload: Boolean,
    ) {
        stored = details
        this.categories = categories
        this.languages = languages
        categoryChoices.setAll(categories.map { it.title })
        languageChoices.setAll(languages.map { it.name })
        title.set(details.title)
        description.set(details.description)
        tags.set(details.tags.joinToString(","))
        thumbnail.set(details.thumbnail.orEmpty())
        privacy.set(PRIVACIES.indexOf(details.privacy))
        publishAtOn.set(details.publishAt != null)
        publishAt.set(details.publishAt?.let { LocalDateTime.ofInstant(it, zone) })
        category.set(categories.indexOfFirst { it.id == details.category })
        language.set(languages.indexOfFirst { it.id == details.language })
        license.set(details.license?.ordinal ?: -1)
        embeddable.set(details.embeddable ?: false)
        publicStats.set(details.publicStats ?: false)
        notifySubscribers.set(details.notifySubscribers)
        autoLevels.set(details.autoLevels)
        stabilize.set(details.stabilize)
        madeForKids.set(details.madeForKids)
    }

    /** The edited details; tags split at ",", trimmed, empty ones dropped (DEC Q39b). */
    fun details(): VideoDetails = stored.copy(
        title = title.get(),
        description = description.get(),
        tags = tags.get().split(",").map { it.trim() }.filter { it.isNotEmpty() },
        thumbnail = thumbnail.get().ifEmpty { null },
        privacy = PRIVACIES.getOrNull(privacy.get()) ?: stored.privacy,
        category = categories.getOrNull(category.get())?.id ?: stored.category,
        language = languages.getOrNull(language.get())?.id ?: stored.language,
        license = License.entries.getOrNull(license.get()) ?: stored.license,
        embeddable = switch(stored.embeddable, embeddable.get()),
        publicStats = switch(stored.publicStats, publicStats.get()),
        notifySubscribers = notifySubscribers.get(),
        autoLevels = autoLevels.get(),
        stabilize = stabilize.get(),
        madeForKids = madeForKids.get(),
    )

    /** An unset switch that was not ticked stays unset. */
    private fun switch(stored: Boolean?, shown: Boolean): Boolean? = if (stored == null && !shown) null else shown

    private companion object {
        val PRIVACIES = listOf(Privacy.PUBLIC, Privacy.UNLISTED, Privacy.PRIVATE)
    }
}
