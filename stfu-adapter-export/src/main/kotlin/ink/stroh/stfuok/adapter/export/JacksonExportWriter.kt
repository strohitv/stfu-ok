package ink.stroh.stfuok.adapter.export

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.outbound.ExportWriter
import tools.jackson.core.util.DefaultIndenter
import tools.jackson.core.util.DefaultPrettyPrinter
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.nio.file.Files
import java.nio.file.Path

/**
 * [ExportWriter] with Jackson 3 (DEC Q81): UTF-8, pretty-printed with "\n" on every OS, camelCase keys in the order
 * written here, instants and durations as ISO-8601 text, enums by name, missing values as null. Every value is
 * mapped by hand, so nothing reaches the file by accident (no resume data, DEC Q80).
 */
class JacksonExportWriter : ExportWriter {
    private val mapper = JsonMapper.builder().build()
    private val printer = DefaultPrettyPrinter().apply {
        indentObjectsWith(DefaultIndenter("  ", "\n"))
        indentArraysWith(DefaultIndenter("  ", "\n"))
    }

    override fun write(target: String, export: DataExport) {
        val json = mapper.writer().with(printer).writeValueAsString(document(export)) + "\n"
        Files.writeString(Path.of(target), json)
    }

    private fun document(export: DataExport): ObjectNode = mapper.createObjectNode().apply {
        put("formatVersion", export.formatVersion)
        put("exportedAt", export.exportedAt.toString())
        put("appVersion", export.appVersion)
        putArray("accounts")
        set("settings", settings(export.settings))
    }

    private fun settings(settings: SettingsData): ObjectNode = mapper.createObjectNode().apply {
        set("autoUploader", autoUploader(settings.autoUploader))
        set("updater", updater(settings.updater))
        set("playlistService", playlistService(settings.playlistService))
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

    private fun playlistService(settings: PlaylistServiceSettings): ObjectNode = mapper.createObjectNode().apply {
        put("enabled", settings.enabled)
        put("host", settings.host)
        put("port", settings.port)
        put("user", settings.user)
    }
}
