package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.components.NotificationSettingsModel
import ink.stroh.stfuok.adapter.ui.components.PlaylistChoice
import ink.stroh.stfuok.adapter.ui.components.PlaylistTargetModel
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.CreateTemplate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveTemplate
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateTemplateScripts
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.Property
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executor

/**
 * The window "Templates bearbeiten" (old W6, DEC Q167-Q178, Q171): the connected channel's templates in use, one
 * edited at a time. Choices are texts and indexes, so the controller needs no core types. Port calls run on [core]
 * (DEC Q31h), the properties change on [fx] only.
 */
class TemplateEditModel(
    private val accounts: AccountPort,
    private val templates: TemplatePort,
    private val catalog: CategoryLanguagePort,
    private val playlists: PlaylistPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
    /** PS8 P7: whether stfu-ok has a playlist service; read on the core executor when the window opens. */
    private val playlistServiceReady: () -> Boolean = { true },
    /** CS6: Legacy C# Support's folder and check; none where it is not wired. */
    legacyCSharpSupport: ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort? = null,
    /** CS6 P2, DEC Q362: the box only on Windows. */
    windows: Boolean = false,
) {
    /** The names of the templates in use, in their order. */
    val entries: ObservableList<String> = FXCollections.observableArrayList()
    val selected: IntegerProperty = SimpleIntegerProperty(-1)

    /** True while a template is selected. */
    val editable: BooleanProperty = SimpleBooleanProperty(false)

    /** True when a field differs from what was read (DEC Q171: asked before switching or closing). */
    val dirty: BooleanProperty = SimpleBooleanProperty(false)

    val categoryChoices: ObservableList<String> = FXCollections.observableArrayList()
    val languageChoices: ObservableList<String> = FXCollections.observableArrayList()
    val privacyChoices: List<String> = PRIVACIES.map { messages.text("templates.privacy.${it.name}") }
    val licenseChoices: List<String> = License.entries.map { messages.text("templates.license.${it.name}") }

    val name: StringProperty = SimpleStringProperty("")
    val title: StringProperty = SimpleStringProperty("")
    val description: StringProperty = SimpleStringProperty("")
    val tags: StringProperty = SimpleStringProperty("")
    val thumbnail: StringProperty = SimpleStringProperty("")
    val category: IntegerProperty = SimpleIntegerProperty(-1)
    val language: IntegerProperty = SimpleIntegerProperty(-1)
    val privacy: IntegerProperty = SimpleIntegerProperty(0)
    val license: IntegerProperty = SimpleIntegerProperty(0)
    val embeddable: BooleanProperty = SimpleBooleanProperty(false)
    val publicStats: BooleanProperty = SimpleBooleanProperty(false)
    val notifySubscribers: BooleanProperty = SimpleBooleanProperty(false)
    val autoLevels: BooleanProperty = SimpleBooleanProperty(false)
    val stabilize: BooleanProperty = SimpleBooleanProperty(false)
    val madeForKids: BooleanProperty = SimpleBooleanProperty(false)
    val expertMode: BooleanProperty = SimpleBooleanProperty(false)

    /** "Video geplant veröffentlichen" (DEC Q183): only for "Privat" ([publishAtEnabled]); another value unticks it. */
    val shouldPublishAt: BooleanProperty = SimpleBooleanProperty(false)
    val publishAtEnabled: BooleanProperty = SimpleBooleanProperty(false)

    /** "Veröffentlichungszeiten" (old W6): weekday, time and days to skip of each publish time. */
    val slots: ObservableList<SlotRow> = FXCollections.observableArrayList()

    /** "Veröffentlichungsdatum nächstes Video" (DEC Q182): saved on its own, only when it changed. */
    val nextUpload: ObjectProperty<LocalDateTime?> = SimpleObjectProperty(null)

    /** The old weekday choice: "Täglich", then Monday to Sunday. */
    val weekdayChoices: List<String> = listOf(messages.text("templates.weekday.daily")) +
        DayOfWeek.entries.map { messages.text("templates.weekday.${it.name}") }
    val preparationScript: StringProperty = SimpleStringProperty("")
    val cleanupScript: StringProperty = SimpleStringProperty("")
    val extraJars: StringProperty = SimpleStringProperty("")

    /** Legacy C# Support (CS6). */
    val legacyCSharp = LegacyCSharpChoice(legacyCSharpSupport, windows, messages, core, fx, caller)

    /** The old counters (W6): "Länge Titel: n / 100 Zeichen", description 5000, tags 500. */
    val titleCount: StringProperty = SimpleStringProperty("")
    val descriptionCount: StringProperty = SimpleStringProperty("")
    val tagsCount: StringProperty = SimpleStringProperty("")

    /** The planned videos (DEC Q170): name and whether every field has a value ("Alles ausgefüllt"). */
    val planned: ObservableList<PlannedRow> = FXCollections.observableArrayList()

    /** Tab "Playlists" (DEC Q190-Q192) and tab "Benachrichtigungen" (DEC Q194). */
    val playlistTarget = PlaylistTargetModel(messages)
    val notifications = NotificationSettingsModel(messages)

    /** Shows a German error text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Shows the window, once the first read worked; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    /** JavaFX thread only. */
    private var channel: AccountId? = null
    private var listed: List<TemplateSummary> = emptyList()
    private var categories: List<VideoCategory> = emptyList()
    private var languages: List<VideoLanguage> = emptyList()
    private var cachedPlaylists: List<PlaylistChoice> = emptyList()
    private var mailLogin = false
    private var current: Template? = null
    private var filling = false
    private val plannedVideos = mutableListOf<PlannedVideo>()
    private val publishTimes = mutableListOf<PublishTime>()

    init {
        counter(title, titleCount, "templates.count.title")
        counter(description, descriptionCount, "templates.count.description")
        counter(tags, tagsCount, "templates.count.tags")
        listOf<Property<*>>(
            name, title, description, tags, thumbnail, category, language, privacy, license, embeddable, publicStats, notifySubscribers,
            autoLevels, stabilize, madeForKids, expertMode, shouldPublishAt, nextUpload, preparationScript, cleanupScript, extraJars,
            legacyCSharp.ticked,
            playlistTarget.add, playlistTarget.selected, playlistTarget.viaService, notifications.receiver, *notifications.desktop.toTypedArray(), *notifications.mail.toTypedArray(),
        ).forEach { property -> property.addListener { _, _, _ -> if (!filling && current != null) dirty.set(true) } }
        privacy.addListener { _, _, index ->
            publishAtEnabled.set(PRIVACIES.getOrNull(index.toInt()) == Privacy.PRIVATE)
            if (!publishAtEnabled.get()) shouldPublishAt.set(false)
        }
    }

    fun open() = core.execute {
        val overview = (accounts.accounts(caller) as? UseCaseResult.Success)?.value ?: return@execute
        val connected = overview.accounts.firstOrNull { it.authorized }?.account?.id ?: return@execute
        val read = readList(connected) ?: return@execute
        val readCategories = (catalog.categories(caller, connected) as? UseCaseResult.Success)?.value.orEmpty()
        val readLanguages = (catalog.languages(caller, connected) as? UseCaseResult.Success)?.value.orEmpty()
        val readPlaylists = (playlists.playlists(caller, connected) as? UseCaseResult.Success)?.value.orEmpty()
        val serviceReady = playlistServiceReady()
        fx.execute {
            playlistTarget.serviceReady.set(serviceReady)
            channel = connected
            categories = readCategories
            languages = readLanguages
            cachedPlaylists = readPlaylists.map { PlaylistChoice(it.id, it.title) }
            mailLogin = overview.mailLogin != null
            categoryChoices.setAll(readCategories.map { it.title })
            languageChoices.setAll(readLanguages.map { it.name })
            showList(read)
            onOpen()
        }
    }

    /** Reads the template at [index] and fills the window with it (DEC Q171). */
    fun select(index: Int) {
        val summary = listed.getOrNull(index)
        selected.set(index)
        if (summary == null) {
            current = null
            editable.set(false)
            dirty.set(false)
            return
        }
        core.execute {
            val template = (templates.template(caller, summary.id) as? UseCaseResult.Success)?.value ?: return@execute
            fx.execute { fill(template) }
        }
    }

    /**
     * "Speichern" (DEC Q167, Q171, Q182): the values, then the scripts and the next upload suggestion if they changed; reads
     * the list again and keeps the selection.
     */
    fun save() {
        val stored = current ?: return
        val account = channel ?: return
        val index = selected.get()
        val changed = edited(stored)
        val scriptsChanged = listOf(changed.preparationScript, changed.cleanupScript, changed.extraJars, changed.legacyCSharp) !=
            listOf(stored.preparationScript, stored.cleanupScript, stored.extraJars, stored.legacyCSharp)
        val suggestion = nextUpload.get()
        core.execute {
            val result = templates.update(caller, changed).let { updated ->
                if (updated is UseCaseResult.Success && scriptsChanged) {
                    templates.updateScripts(
                        caller,
                        UpdateTemplateScripts(stored.id, changed.preparationScript, changed.cleanupScript, changed.extraJars, changed.legacyCSharp),
                    )
                } else {
                    updated
                }
            }.then { saved ->
                if (suggestion != stored.nextUploadSuggestion) templates.setNextUploadSuggestion(caller, stored.id, suggestion) else UseCaseResult.Success(saved)
            }
            when (result) {
                is UseCaseResult.Failure -> fx.execute { onError(errorText(result.error)) }
                is UseCaseResult.Success -> readList(account)?.let { read -> fx.execute { showList(read); select(index) } }
            }
        }
    }

    /** "Videos planen" opens (DEC Q170): every planned video gets exactly the current placeholder fields; unused values go. */
    fun refreshPlannedFields() {
        val names = placeholderNames()
        plannedVideos.replaceAll { video -> video.copy(fields = names.associateWith(video::field)) }
        showPlanned()
    }

    /** The fields of the planned video at [index]; a field used only in the description is multi-line (analysis/06 1.4). */
    fun plannedFields(index: Int): List<PlannedField> {
        val video = plannedVideos.getOrNull(index) ?: return emptyList()
        val template = current?.let(::edited) ?: return emptyList()
        return placeholderNames().map { PlannedField(it, video.field(it), template.isOnlyInDescription(it)) }
    }

    fun setPlannedField(index: Int, field: String, value: String) {
        val video = plannedVideos.getOrNull(index) ?: return
        plannedVideos[index] = video.copy(fields = video.fields + (field to value))
        plannedChanged()
    }

    /** "+" of "Videos planen" (W7): a new planned video with empty fields; null adds nothing. */
    fun addPlanned(chosen: String?) {
        if (chosen == null || current == null) return
        plannedVideos += PlannedVideo(chosen, placeholderNames().associateWith { "" })
        plannedChanged()
    }

    fun removePlanned(index: Int) {
        if (index !in plannedVideos.indices) return
        plannedVideos.removeAt(index)
        plannedChanged()
    }

    fun clearPlanned() {
        plannedVideos.clear()
        plannedChanged()
    }

    private fun plannedChanged() {
        showPlanned()
        if (!filling) dirty.set(true)
    }

    private fun showPlanned() {
        val names = placeholderNames()
        planned.setAll(plannedVideos.map { video -> PlannedRow(video.name, names.all { video.field(it).isNotBlank() }) })
    }

    /** The template's own field names, for the script completion (DEC Q234). */
    fun fieldNames(): List<String> = placeholderNames()

    private fun placeholderNames(): List<String> = current?.let(::edited)?.placeholderNames().orEmpty()

    private fun counter(text: StringProperty, count: StringProperty, key: String) {
        text.addListener { _, _, value -> count.set(messages.text(key, value?.length ?: 0)) }
        count.set(messages.text(key, 0))
    }

    /** "+" (DEC Q167, Q39f): a new template named [chosen] with the German script headers, then selected; null adds nothing. */
    fun add(chosen: String?) {
        val account = channel ?: return
        if (chosen == null) return
        change {
            templates.create(caller, CreateTemplate(account, chosen)).then { created ->
                val headers = UpdateTemplateScripts(
                    created.id, messages.text("templates.header.preparation"), messages.text("templates.header.cleanup"),
                    messages.text("templates.header.jars"), legacyCSharp = false,
                )
                templates.updateScripts(caller, headers).then { UseCaseResult.Success(Selection.Of(created.id)) }
            }
        }
    }

    /** "⁂" (DEC Q167): the copy is selected. */
    fun duplicate() {
        val id = currentId() ?: return
        change { templates.duplicate(caller, id).then { UseCaseResult.Success(Selection.Of(it.id)) } }
    }

    /** "↑" (DEC Q167): the selection follows the template. */
    fun moveUp() = moveSelected(MoveDirection.UP)

    /** "↓" (DEC Q167). */
    fun moveDown() = moveSelected(MoveDirection.DOWN)

    private fun moveSelected(direction: MoveDirection) {
        val id = currentId() ?: return
        change { templates.move(caller, MoveTemplate(id, direction)).then { UseCaseResult.Success(Selection.Of(id)) } }
    }

    /** "-" (DEC Q168): into the recycle bin, without asking (like the old "-"). */
    fun remove() {
        val id = currentId() ?: return
        change { templates.remove(caller, id).then { UseCaseResult.Success(Selection.None) } }
    }

    /** "x" (DEC Q178): every template in use into the recycle bin; the view asks first. */
    fun removeAll() {
        val account = channel ?: return
        change { templates.removeAll(caller, account).then { UseCaseResult.Success(Selection.None) } }
    }

    private fun currentId() = current?.id?.takeIf { editable.get() }

    /** What is selected after a change. */
    private sealed interface Selection {
        data class Of(val id: TemplateId) : Selection
        data object None : Selection
    }

    /** Runs [call] on the core executor; on success reads the list again and selects, else shows the error. */
    private fun change(call: () -> UseCaseResult<Selection>) {
        val account = channel ?: return
        core.execute {
            when (val result = call()) {
                is UseCaseResult.Failure -> fx.execute { onError(errorText(result.error)) }
                is UseCaseResult.Success -> readList(account)?.let { read ->
                    val index = (result.value as? Selection.Of)?.let { wanted -> read.indexOfFirst { it.id == wanted.id } } ?: -1
                    fx.execute { showList(read); select(index) }
                }
            }
        }
    }

    private inline fun <T, R> UseCaseResult<T>.then(next: (T) -> UseCaseResult<R>): UseCaseResult<R> = when (this) {
        is UseCaseResult.Failure -> this
        is UseCaseResult.Success -> next(value)
    }

    /** "Verwerfen" (DEC Q171): the stored values again. */
    fun discard() {
        current?.let(::fill)
    }

    /** The stored template with the values of the window. */
    private fun edited(stored: Template): Template = stored.copy(
        name = name.get(),
        title = title.get(),
        description = description.get(),
        tags = tags.get(),
        thumbnailPath = thumbnail.get(),
        categoryId = categories.getOrNull(category.get())?.id?.toIntOrNull() ?: stored.categoryId,
        defaultLanguage = languages.getOrNull(language.get())?.id ?: stored.defaultLanguage,
        privacy = PRIVACIES.getOrElse(privacy.get()) { stored.privacy },
        license = License.entries.getOrElse(license.get()) { stored.license },
        embeddable = embeddable.get(),
        publicStatsViewable = publicStats.get(),
        notifySubscribers = notifySubscribers.get(),
        autoLevels = autoLevels.get(),
        stabilize = stabilize.get(),
        madeForKids = madeForKids.get(),
        expertMode = expertMode.get(),
        shouldPublishAt = shouldPublishAt.get(),
        publishTimes = publishTimes.toList(),
        addToPlaylist = playlistTarget.add.get(),
        playlistId = playlistTarget.playlistId(),
        playlistViaService = playlistTarget.viaService.get(),
        notifications = NotificationSettings(
            desktop = NotificationEvent.entries.filterIndexed { index, _ -> notifications.desktopFlags()[index] }.toSet(),
            mail = NotificationEvent.entries.filterIndexed { index, _ -> notifications.mailFlags()[index] }.toSet(),
            mailReceiver = notifications.receiver.get(),
        ),
        preparationScript = preparationScript.get(),
        cleanupScript = cleanupScript.get(),
        extraJars = extraJars.get(),
        legacyCSharp = legacyCSharp.ticked.get(),
        plannedVideos = plannedVideos.toList(),
    )

    /** DEC Q169: INVALID_TEMPLATE names its fields in German; any other error has its own text. */
    private fun errorText(error: UseCaseError): String =
        if (error.code == ErrorCode.INVALID_TEMPLATE) {
            messages.text(error.code.messageKey, error.parameters.joinToString(", ") { messages.text("templates.field.$it") })
        } else {
            messages.text(error.message)
        }

    private fun fill(template: Template) {
        filling = true
        current = template
        name.set(template.name)
        title.set(template.title)
        description.set(template.description)
        tags.set(template.tags)
        thumbnail.set(template.thumbnailPath)
        category.set(categories.indexOfFirst { it.id == "${template.categoryId}" })
        language.set(languages.indexOfFirst { it.id == template.defaultLanguage })
        privacy.set(PRIVACIES.indexOf(template.privacy))
        license.set(template.license.ordinal)
        embeddable.set(template.embeddable)
        publicStats.set(template.publicStatsViewable)
        notifySubscribers.set(template.notifySubscribers)
        autoLevels.set(template.autoLevels)
        stabilize.set(template.stabilize)
        madeForKids.set(template.madeForKids)
        expertMode.set(template.expertMode)
        shouldPublishAt.set(template.shouldPublishAt)
        nextUpload.set(template.nextUploadSuggestion)
        publishTimes.clear()
        publishTimes += template.publishTimes
        showSlots()
        preparationScript.set(template.preparationScript)
        cleanupScript.set(template.cleanupScript)
        extraJars.set(template.extraJars)
        legacyCSharp.ticked.set(template.legacyCSharp)
        playlistTarget.fill(template.addToPlaylist, template.playlistId, cachedPlaylists, template.playlistViaService)
        notifications.fill(
            NotificationEvent.entries.map { it in template.notifications.desktop },
            NotificationEvent.entries.map { it in template.notifications.mail },
            template.notifications.mailReceiver,
            mailLogin,
        )
        plannedVideos.clear()
        plannedVideos += template.plannedVideos
        showPlanned()
        editable.set(true)
        dirty.set(false)
        filling = false
    }

    /** "Hinzufügen": a publish time on the chosen weekday ([weekdayChoices] index), or seven for "Täglich" (index 0). */
    fun addSlot(weekday: Int, time: LocalTime) {
        val days = if (weekday == 0) DayOfWeek.entries else listOf(DayOfWeek.of(weekday))
        publishTimes += days.map { PublishTime(it, time, 0) }
        slotsChanged()
    }

    /** "+1" "-1" "+7" "-7": changes the days to skip of the times at [indexes], never below 0. */
    fun skip(indexes: List<Int>, days: Int) {
        indexes.filter { it in publishTimes.indices }.forEach { publishTimes[it] = publishTimes[it].let { t -> t.copy(skipDays = maxOf(0, t.skipDays + days)) } }
        slotsChanged()
    }

    /**
     * "↑" "↓" as in the old window: each selected time moves past an unselected neighbour, a selected block at the edge
     * stays. Gives the new selection.
     */
    fun moveSlots(indexes: List<Int>, up: Boolean): List<Int> {
        val selection = indexes.toMutableSet()
        val step = if (up) -1 else 1
        val order = if (up) publishTimes.indices else publishTimes.indices.reversed()
        var moved = false
        for (i in order) {
            val target = i + step
            if (i in selection && target in publishTimes.indices && target !in selection) {
                publishTimes[i] = publishTimes[target].also { publishTimes[target] = publishTimes[i] }
                selection -= i
                selection += target
                moved = true
            }
        }
        if (moved) slotsChanged()
        return selection.sorted()
    }

    /** "-": removes the times at [indexes]. */
    fun removeSlots(indexes: List<Int>) {
        indexes.filter { it in publishTimes.indices }.sortedDescending().forEach { publishTimes.removeAt(it) }
        slotsChanged()
    }

    /** "x": removes every time. */
    fun clearSlots() {
        publishTimes.clear()
        slotsChanged()
    }

    private fun slotsChanged() {
        showSlots()
        if (current != null) dirty.set(true)
    }

    private fun showSlots() {
        slots.setAll(
            publishTimes.map {
                SlotRow(
                    messages.text("templates.weekday.${it.dayOfWeek.name}"),
                    messages.text("templates.slot.time", it.time.format(TIME)),
                    messages.text("templates.slot.skip", it.skipDays),
                )
            },
        )
    }

    /** On the core executor. */
    private fun readList(account: AccountId): List<TemplateSummary>? = (templates.list(caller, account) as? UseCaseResult.Success)?.value

    private fun showList(read: List<TemplateSummary>) {
        listed = read
        entries.setAll(read.map { it.name })
    }

    private companion object {
        /** The old order of the choice: "Öffentlich", "Nicht sichtbar", "Privat". */
        val PRIVACIES = listOf(Privacy.PUBLIC, Privacy.UNLISTED, Privacy.PRIVATE)
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

/** A publish time in the list of "Veröffentlichungszeiten": "Montag", "18:00 Uhr", "0 Tage". */
data class SlotRow(val day: String, val time: String, val skip: String)

/** A planned video in the list of "Videos planen" (DEC Q170). */
data class PlannedRow(val name: String, val complete: Boolean)

/** A field of a planned video: the placeholder name, its value, and whether it gets a multi-line editor. */
data class PlannedField(val name: String, val value: String, val multiLine: Boolean)
