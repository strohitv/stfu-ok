package ink.stroh.stfuok.adapter.export

import ink.stroh.stfuok.core.domain.AccountData
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.outbound.ExportWriter
import tools.jackson.core.util.DefaultIndenter
import tools.jackson.core.util.DefaultPrettyPrinter
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * [ExportWriter] with Jackson 3 (DEC Q81): UTF-8, pretty-printed with "\n" on every OS, camelCase keys in the order
 * written here, instants and durations as ISO-8601 text, enums by name, missing values as null. Every value is
 * mapped by hand, so nothing reaches the file by accident (no resume data, DEC Q80). The text goes to a temp file
 * in the target folder first, which then replaces the target (DEC Q79): an old export stays whole if writing fails.
 */
class JacksonExportWriter(private val move: (Path, Path) -> Unit = ::replace) : ExportWriter {
    private val mapper = JsonMapper.builder().build()
    private val printer = DefaultPrettyPrinter().apply {
        indentObjectsWith(DefaultIndenter("  ", "\n"))
        indentArraysWith(DefaultIndenter("  ", "\n"))
    }

    override fun write(target: String, export: DataExport) {
        val json = mapper.writer().with(printer).writeValueAsString(document(export)) + "\n"
        val file = Path.of(target).toAbsolutePath()
        val temp = Files.createTempFile(file.parent, ".${file.fileName}-", ".tmp")
        try {
            Files.writeString(temp, json)
            move(temp, file)
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    private fun document(export: DataExport): ObjectNode = mapper.createObjectNode().apply {
        put("formatVersion", export.formatVersion)
        put("exportedAt", export.exportedAt.toString())
        put("appVersion", export.appVersion)
        putArray("accounts").apply { export.accounts.forEach { add(account(it)) } }
        set("settings", settings(export.settings))
    }

    /** The account id stands once per account, not in every item below it. */
    private fun account(data: AccountData): ObjectNode = mapper.createObjectNode().apply {
        putObject("account").apply {
            put("id", data.account.id.value)
            put("channelId", data.account.channelId)
            put("title", data.account.title)
            put("region", data.account.region)
            put("mailPermission", data.account.mailPermission)
        }
        putArray("templates").apply { data.templates.forEach { add(template(it)) } }
        putArray("watchPaths").apply { data.watchPaths.forEach { add(watchPath(it)) } }
        putArray("queueEntries").apply { data.queueEntries.forEach { add(queueEntry(it)) } }
        putArray("archiveEntries").apply { data.archiveEntries.forEach { add(archiveEntry(it)) } }
    }

    private fun template(template: Template): ObjectNode = mapper.createObjectNode().apply {
        put("id", template.id.value)
        put("name", template.name)
        put("title", template.title)
        put("description", template.description)
        put("tags", template.tags)
        put("thumbnailPath", template.thumbnailPath)
        put("categoryId", template.categoryId)
        put("defaultLanguage", template.defaultLanguage)
        put("privacy", template.privacy.name)
        put("license", template.license.name)
        put("embeddable", template.embeddable)
        put("publicStatsViewable", template.publicStatsViewable)
        put("notifySubscribers", template.notifySubscribers)
        put("autoLevels", template.autoLevels)
        put("stabilize", template.stabilize)
        put("madeForKids", template.madeForKids)
        put("shouldPublishAt", template.shouldPublishAt)
        putArray("publishTimes").apply {
            template.publishTimes.forEach { time ->
                addObject().apply {
                    put("dayOfWeek", time.dayOfWeek.name)
                    put("time", time.time.toString())
                    put("skipDays", time.skipDays)
                }
            }
        }
        put("nextUploadSuggestion", template.nextUploadSuggestion?.toString())
        put("addToPlaylist", template.addToPlaylist)
        put("playlistId", template.playlistId)
        put("sendToPlaylistService", template.sendToPlaylistService)
        put("playlistServiceAccountId", template.playlistServiceAccountId)
        put("playlistServicePlaylistId", template.playlistServicePlaylistId)
        put("playlistServicePlaylistTitle", template.playlistServicePlaylistTitle)
        putArray("plannedVideos").apply {
            template.plannedVideos.forEach { planned ->
                addObject().apply {
                    put("name", planned.name)
                    putObject("fields").apply { planned.fields.forEach { (name, value) -> put(name, value) } }
                }
            }
        }
        put("expertMode", template.expertMode)
        put("preparationScript", template.preparationScript)
        put("cleanupScript", template.cleanupScript)
        put("extraJars", template.extraJars)
        set("notifications", notifications(template.notifications))
        put("removedAt", template.removedAt?.toString())
    }

    private fun watchPath(path: WatchPath): ObjectNode = mapper.createObjectNode().apply {
        put("id", path.id.value)
        put("directory", path.directory)
        put("templateId", path.templateId.value)
        put("filterPatterns", path.filterPatterns)
        put("recursive", path.recursive)
        put("includeHidden", path.includeHidden)
        put("inactive", path.inactive)
        put("searchOrder", path.searchOrder.name)
        put("moveAfterUpload", path.moveAfterUpload)
        put("moveTarget", path.moveTarget)
    }

    /** Never the resume data (DEC Q80), nor the version, which only guards concurrent changes in the database. */
    private fun queueEntry(entry: QueueEntry): ObjectNode = mapper.createObjectNode().apply {
        put("id", entry.id.value)
        put("videoFile", entry.videoFile)
        put("templateId", entry.templateId?.value)
        put("state", entry.state.name)
        put("skipped", entry.skipped)
        set("details", details(entry.details))
        put("videoId", entry.videoId)
        put("error", entry.error?.name)
        putArray("doneSteps").apply { entry.doneSteps.sorted().forEach { add(it.name) } }
        put("notice", entry.notice?.name)
        put("moveTarget", entry.moveTarget)
        put("runsCleanup", entry.runsCleanup)
        set("notifications", notifications(entry.notifications))
        put("uploadStarted", entry.uploadStarted)
        putArray("changedDetails").apply { entry.changedDetails.sorted().forEach { add(it.name) } }
    }

    private fun details(details: VideoDetails): ObjectNode = mapper.createObjectNode().apply {
        put("title", details.title)
        put("description", details.description)
        putArray("tags").apply { details.tags.forEach(::add) }
        put("category", details.category)
        put("language", details.language)
        put("license", details.license?.name)
        put("privacy", details.privacy?.name)
        put("publishAt", details.publishAt?.toString())
        put("embeddable", details.embeddable)
        put("publicStats", details.publicStats)
        put("thumbnail", details.thumbnail)
        put("playlistId", details.playlistId)
        put("notifySubscribers", details.notifySubscribers)
        put("autoLevels", details.autoLevels)
        put("stabilize", details.stabilize)
        put("madeForKids", details.madeForKids)
    }

    private fun archiveEntry(entry: ArchiveEntry): ObjectNode = mapper.createObjectNode().apply {
        put("id", entry.id.value)
        put("videoFile", entry.videoFile)
        put("templateId", entry.templateId?.value)
        put("archivedAt", entry.archivedAt.toString())
        put("title", entry.title)
    }

    /** Events in their fixed order, so the same settings always give the same text. */
    private fun notifications(settings: NotificationSettings): ObjectNode = mapper.createObjectNode().apply {
        putArray("desktop").apply { settings.desktop.sorted().forEach { add(it.name) } }
        putArray("mail").apply { settings.mail.sorted().forEach { add(it.name) } }
        put("mailReceiver", settings.mailReceiver)
    }

    private fun settings(settings: SettingsData): ObjectNode = mapper.createObjectNode().apply {
        set("autoUploader", autoUploader(settings.autoUploader))
        set("updater", updater(settings.updater))
        set("playlistService", playlistService(settings.playlistService))
        set("endAction", endAction(settings.endAction))
        set("templates", mapper.createObjectNode().put("madeForKidsDefault", settings.templates.madeForKidsDefault))
        set("ui", mapper.createObjectNode().put("language", settings.ui.language))
    }

    private fun autoUploader(settings: AutoUploaderSettings): ObjectNode = mapper.createObjectNode().apply {
        put("stabilityPeriod", settings.stabilityPeriod.toString())
        put("ignoredFiles", settings.ignoredFiles)
        put("pollingInterval", settings.pollingInterval.toString())
        put("safetyRescanInterval", settings.safetyRescanInterval?.toString())
        put("missesForPolling", settings.missesForPolling)
        put("missWindow", settings.missWindow.toString())
    }

    private fun updater(settings: UpdaterSettings): ObjectNode = mapper.createObjectNode().apply {
        put("showReleaseNotes", settings.showReleaseNotes)
        put("includePreReleases", settings.includePreReleases)
        put("lastStartedVersion", settings.lastStartedVersion)
    }

    private fun endAction(settings: EndActionSettings): ObjectNode = mapper.createObjectNode().apply {
        put("commandLine", settings.commandLine)
        put("closeAppWhenCommandStarts", settings.closeAppWhenCommandStarts)
        put("scriptPath", settings.scriptPath)
        put("closeAppWhenScriptStarts", settings.closeAppWhenScriptStarts)
    }

    private fun playlistService(settings: PlaylistServiceSettings): ObjectNode = mapper.createObjectNode().apply {
        put("enabled", settings.enabled)
        put("host", settings.host)
        put("port", settings.port)
        put("user", settings.user)
    }
}

/** An atomic move where the file system offers one, else a plain replacing move. */
private fun replace(source: Path, target: Path) {
    try {
        Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } catch (_: AtomicMoveNotSupportedException) {
        Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
    }
}
