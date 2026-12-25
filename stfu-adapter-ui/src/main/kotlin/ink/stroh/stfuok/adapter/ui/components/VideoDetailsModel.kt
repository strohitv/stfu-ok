package ink.stroh.stfuok.adapter.ui.components

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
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
class VideoDetailsModel(private val messages: UiMessages, private val zone: ZoneId) {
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

    /** Only "Privat" can be scheduled (EditVideoGrid.cs:161, :311). */
    val publishAtEnabled: BooleanProperty = SimpleBooleanProperty(false)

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

    /** Notify subscribers, auto levels and stabilize show only for a new upload (EditVideoGrid.cs:78). */
    val newUpload: BooleanProperty = SimpleBooleanProperty(true)

    val notifications = NotificationSettingsModel(messages)
    val playlist = PlaylistTargetModel(messages)

    /** The old C3 counters (EditVideoGrid.cs:194-282), flagged red when too long. */
    val titleCount: StringProperty = SimpleStringProperty("")
    val titleTooLong: BooleanProperty = SimpleBooleanProperty(false)
    val descriptionCount: StringProperty = SimpleStringProperty("")
    val descriptionTooLong: BooleanProperty = SimpleBooleanProperty(false)
    val tagsCount: StringProperty = SimpleStringProperty("")
    val tagsTooLong: BooleanProperty = SimpleBooleanProperty(false)

    init {
        title.addListener { _, _, text -> count(text.length, MAX_TITLE, titleCount, titleTooLong) }
        description.addListener { _, _, text -> count(text.length, MAX_DESCRIPTION, descriptionCount, descriptionTooLong) }
        tags.addListener { _, _, text -> countTags(split(text)) }
        privacy.addListener { _, _, index ->
            publishAtEnabled.set(PRIVACIES.getOrNull(index.toInt()) == Privacy.PRIVATE)
            if (!publishAtEnabled.get()) publishAtOn.set(false)
        }
        count(0, MAX_TITLE, titleCount, titleTooLong)
        count(0, MAX_DESCRIPTION, descriptionCount, descriptionTooLong)
        countTags(emptyList())
    }

    private fun count(length: Int, maximum: Int, text: StringProperty, tooLong: BooleanProperty) {
        text.set(used(length, maximum))
        tooLong.set(length > maximum)
    }

    private fun used(length: Int, maximum: Int) = messages.text("videoDetails.count", length, maximum, maximum - length)

    /** Tags longer than 100 are named, with the count of the valid ones (EditVideoGrid.cs:263-282). */
    private fun countTags(tags: List<String>) {
        val all = tags.joinToString(",")
        val invalid = tags.filter { it.length > MAX_TAG }
        val lines = mutableListOf(used(all.length, MAX_TAGS))
        if (invalid.isNotEmpty()) {
            lines += messages.text("videoDetails.count.invalidTags", MAX_TAG, invalid.joinToString(","))
            val valid = (tags - invalid.toSet()).joinToString(",").length
            lines += messages.text("videoDetails.count.validTags", valid, MAX_TAGS, MAX_TAGS - valid)
        }
        tagsCount.set(lines.joinToString("\n"))
        tagsTooLong.set(all.length > MAX_TAGS || invalid.isNotEmpty())
    }

    private fun split(text: String) = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }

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
        this.newUpload.set(newUpload)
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
        this.notifications.fill(
            NotificationEvent.entries.map { it in notifications.desktop },
            NotificationEvent.entries.map { it in notifications.mail },
            notifications.mailReceiver,
            mailLogin,
        )
        playlist.fill(details.playlistId != null, details.playlistId, playlists, details.playlistViaService)
    }

    /** The edited details; tags split at ",", trimmed, empty ones dropped (DEC Q39b). */
    fun details(): VideoDetails = stored.copy(
        title = title.get(),
        description = description.get(),
        tags = split(tags.get()),
        thumbnail = thumbnail.get().ifEmpty { null },
        privacy = PRIVACIES.getOrNull(privacy.get()) ?: stored.privacy,
        publishAt = publishAt.get()?.takeIf { publishAtOn.get() }?.atZone(zone)?.toInstant(),
        category = categories.getOrNull(category.get())?.id ?: stored.category,
        language = languages.getOrNull(language.get())?.id ?: stored.language,
        license = License.entries.getOrNull(license.get()) ?: stored.license,
        embeddable = switch(stored.embeddable, embeddable.get()),
        publicStats = switch(stored.publicStats, publicStats.get()),
        notifySubscribers = notifySubscribers.get(),
        autoLevels = autoLevels.get(),
        stabilize = stabilize.get(),
        madeForKids = madeForKids.get(),
        playlistId = playlist.playlistId().takeIf { playlist.add.get() },
        playlistViaService = playlist.viaService.get(),
    )

    /** The edited notification settings, in the order of [NotificationEvent]. */
    fun notificationSettings() = NotificationSettings(
        desktop = NotificationEvent.entries.filterIndexed { index, _ -> notifications.desktopFlags()[index] }.toSet(),
        mail = NotificationEvent.entries.filterIndexed { index, _ -> notifications.mailFlags()[index] }.toSet(),
        mailReceiver = notifications.receiver.get(),
    )

    /** An unset switch that was not ticked stays unset. */
    private fun switch(stored: Boolean?, shown: Boolean): Boolean? = if (stored == null && !shown) null else shown

    private companion object {
        val PRIVACIES = listOf(Privacy.PUBLIC, Privacy.UNLISTED, Privacy.PRIVATE)
        const val MAX_TITLE = 100
        const val MAX_DESCRIPTION = 5000
        const val MAX_TAGS = 500
        const val MAX_TAG = 100
    }
}
