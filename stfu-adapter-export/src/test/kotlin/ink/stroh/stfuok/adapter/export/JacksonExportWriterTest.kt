package ink.stroh.stfuok.adapter.export

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.domain.UpdaterSettings
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q81: the export file, UTF-8, pretty-printed, camelCase keys in a fixed order, ISO times, enums by name. */
class JacksonExportWriterTest {

    @TempDir
    lateinit var directory: Path

    private val target by lazy { directory.resolve("export.json") }

    private val settings = SettingsData(AutoUploaderSettings(), UpdaterSettings(), PlaylistServiceSettings())

    private fun written(export: DataExport): String {
        JacksonExportWriter().write(target.toString(), export)
        return Files.readString(target)
    }

    @Test
    fun theFileStartsWithFormatVersionTimeAndAppVersionAndEndsWithTheSettings() {
        val export = DataExport(1, Instant.parse("2026-12-10T08:30:00.123Z"), "1.2.3", emptyList(), settings)

        assertEquals(
            """
            {
              "formatVersion" : 1,
              "exportedAt" : "2026-12-10T08:30:00.123Z",
              "appVersion" : "1.2.3",
              "accounts" : [ ],
              "settings" : {
                "autoUploader" : {
                  "stabilityPeriod" : "PT5S",
                  "ignoredFiles" : "*.part;*.tmp;*.crdownload",
                  "pollingInterval" : "PT10S",
                  "safetyRescanInterval" : "PT10M",
                  "missesForPolling" : 3,
                  "missWindow" : "PT1H"
                },
                "updater" : {
                  "showReleaseNotes" : true,
                  "includePreReleases" : false,
                  "lastStartedVersion" : null
                },
                "playlistService" : {
                  "enabled" : false,
                  "host" : "",
                  "port" : null,
                  "user" : ""
                }
              }
            }
            """.trimIndent() + "\n",
            written(export),
        )
    }
}
