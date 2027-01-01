package ink.stroh.stfuok.adapter.export

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountData
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DataExport
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.PublishTime
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.SettingsData
import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** DEC Q81: the export file, UTF-8, pretty-printed, camelCase keys in a fixed order, ISO times, enums by name. */
class JacksonExportWriterTest {

    @TempDir
    lateinit var directory: Path

    private val target by lazy { directory.resolve("export.json") }

    private val settings = SettingsData(AutoUploaderSettings(), UpdaterSettings(), PlaylistServiceSettings(), EndActionSettings(), TemplateSettings(), ink.stroh.stfuok.core.domain.UiSettings("en"))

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
                  "address" : "localhost",
                  "trustedFingerprint" : null
                },
                "endAction" : {
                  "commandLine" : "",
                  "closeAppWhenCommandStarts" : false,
                  "scriptPath" : "",
                  "closeAppWhenScriptStarts" : false
                },
                "templates" : {
                  "madeForKidsDefault" : false
                },
                "ui" : {
                  "language" : "en"
                }
              }
            }
            """.trimIndent() + "\n",
            written(export),
        )
    }

    private val accountA = Account(AccountId("account-a"), channelId = "UC123", title = "Kanal A", region = "DE", mailPermission = true)

    private val template = Template(
        TemplateId(1), accountA.id, name = "Let's Play", title = "<<<title>>> #<<<number>>>", description = "Teil <<<number>>>",
        tags = "lp, spiel", thumbnailPath = "/thumbs/<<<number>>>.png", categoryId = 22, defaultLanguage = "en",
        privacy = Privacy.UNLISTED, license = License.CREATIVE_COMMONS, embeddable = false, publicStatsViewable = true,
        notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true, shouldPublishAt = true,
        publishTimes = listOf(PublishTime(DayOfWeek.WEDNESDAY, LocalTime.of(18, 0), 0)),
        nextUploadSuggestion = LocalDateTime.parse("2026-12-14T18:00"), addToPlaylist = true, playlistId = "PL1",
        plannedVideos = listOf(PlannedVideo("Teil 2", linkedMapOf("Titel" to "Boss", "Ort" to "Höhle"))),
        expertMode = true, preparationScript = "prepare()", cleanupScript = "cleanup()", extraJars = "/jars/a.jar", legacyCSharp = true,
        notifications = NotificationSettings(
            desktop = setOf(NotificationEvent.UPLOAD_FAILED, NotificationEvent.VIDEO_FOUND),
            mail = setOf(NotificationEvent.UPLOAD_FINISHED),
            mailReceiver = "me@example.org",
        ),
        // DEC Q180: a template in the recycle bin is exported with the time it went there.
        removedAt = Instant.parse("2026-01-03T10:00:00Z"),
    )

    private val queueEntry = QueueEntry(
        accountA.id, TemplateId(1), "/videos/lp/1.mp4", JobState.ERROR, id = QueueEntryId(7), version = 3,
        details = VideoDetails(
            "Boss #1", "Teil 1", listOf("lp", "boss"), "22", "en", License.YOUTUBE, Privacy.PRIVATE,
            Instant.parse("2026-12-14T17:00:00Z"), embeddable = true, publicStats = null, thumbnail = "/thumbs/1.png", playlistId = "PL1",
            notifySubscribers = false, autoLevels = true, stabilize = false, madeForKids = true,
        ),
        videoId = "abc123", error = JobError.UPLOAD_FAILED, doneSteps = setOf(UploadStep.THUMBNAIL, UploadStep.VIDEO),
        notice = JobNotice.RESTARTED_FILE_CHANGED, moveTarget = "/videos/done", uploadStarted = true,
        changedDetails = setOf(DetailField.PRIVACY, DetailField.TITLE),
    )

    private val accountData = AccountData(
        accountA,
        listOf(template),
        // The last detected file is run-time state and never reaches the file (DEC Q165); the golden file has none.
        listOf(
            WatchPath(
                WatchPathId(4), accountA.id, "/videos/lp", TemplateId(1), "*.mp4;*.mkv", true, false, false, SearchOrder.NAME_ASCENDING, true,
                "/videos/done", DetectedFile("/videos/lp/1.mp4", Instant.parse("2026-01-02T10:00:00Z")),
            ),
        ),
        listOf(queueEntry),
        listOf(ArchiveEntry(accountA.id, "/videos/lp/0.mp4", TemplateId(1), Instant.parse("2026-01-01T10:00:00Z"), ArchiveEntryId(2), "Let's Play #0")),
    )

    /** DEC Q80: every value of the account's data, in the order of the golden file. */
    @Test
    fun anAccountIsWrittenWithEveryValueOfItsData() {
        val export = DataExport(1, Instant.parse("2026-12-10T08:30:00Z"), "1.2.3", listOf(accountData), settings)

        assertEquals(golden("one-account.json"), written(export))
    }

    /** DEC Q79: written to a temp file in the target folder and moved over the target, so it is all or nothing. */
    @Test
    fun aFailedWriteLeavesAnOldFileAsItWasAndNoTempFile() {
        Files.writeString(target, "old export")
        val writer = JacksonExportWriter(move = { _, _ -> throw IOException("disk full") })

        assertFailsWith<IOException> { writer.write(target.toString(), DataExport(1, Instant.EPOCH, "1.2.3", emptyList(), settings)) }

        assertEquals("old export" to listOf("export.json"), Files.readString(target) to Files.list(directory).use { it.map { f -> f.fileName.toString() }.toList() })
    }

    @Test
    fun anOldExportFileIsReplacedAndNoTempFileStays() {
        Files.writeString(target, "old export")

        written(DataExport(1, Instant.EPOCH, "1.2.3", emptyList(), settings))

        assertEquals(listOf("export.json"), Files.list(directory).use { it.map { f -> f.fileName.toString() }.toList() })
        assertTrue(Files.readString(target).startsWith("{"))
    }

    /** DEC Q80: even if resume data reached the writer, it would not reach the file. */
    @Test
    fun resumeDataNeverReachesTheFile() {
        val resume = ResumeData("session-secret", 256, 1024, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))
        val withResume = accountData.copy(queueEntries = listOf(queueEntry.copy(resumeData = resume)))

        val text = written(DataExport(1, Instant.parse("2026-12-10T08:30:00Z"), "1.2.3", listOf(withResume), settings))

        assertEquals(golden("one-account.json"), text)
    }

    private fun golden(name: String): String = requireNotNull(javaClass.getResource("/$name")).readText()
}
