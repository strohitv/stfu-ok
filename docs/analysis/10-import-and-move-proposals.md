# 10 Proposals: importing the old JSON files, moving SQLite to PostgreSQL (step D3)

spec/11 "open point", DEC Q82. Proposals only: nothing here is built in
version 1 until the owner decides. Based on analysis/08 1.2 and 1.3, checked
against the legacy source (paths relative to `legacy-csharp/`) and mapped to
the schema and domain of D1-D3. No values from real files appear here.

## 1. Importing the old JSON files

### 1.1 What the old app stores (verified)

The AutoUploader writes JSON.NET files below `./settings/` next to the
executable (`STFU.Executable.AutoUploader/Forms/MainForm.cs:622-713`):

| File | Type | Import |
|---|---|---|
| `accounts.json` | `YoutubeAccount[]` (`STFU.Lib.Youtube.Model/YoutubeAccount.cs:10-19`): `Id` (channel id), `Region`, `Title`, `Access` | channel id, title, region; `Access` holds the tokens and is never read |
| `templates.json` | `Template[]` (`STFU.Lib.Youtube.Automation/Templates/Template.cs:18-189`) | yes, see 1.2 |
| `paths.json` | `Path[]` (`STFU.Lib.Youtube.Automation/Paths/Path.cs:18-62`) | yes, see 1.2 |
| `queue.json` | `YoutubeJob[]` (`STFU.Lib.Youtube/Upload/YoutubeJob.cs:19-88`) | yes, without the upload session, see 1.3 |
| `archive.json` | `YoutubeJob[]`, the same type as the queue (`MainForm.cs:644`) | yes, as archive entries |
| `autouploader.json` | `AutoUploaderSettings` (`STFU.Lib.Youtube.Persistor/Model/AutoUploaderSettings.cs:5`): only `ShowReleaseNotes` | into `UpdaterSettings.showReleaseNotes` |
| `playlistservice.json` | `PlaylistServiceConnection` (`STFU.Lib.Playlistservice/Model/PlaylistServiceConnection.cs:5-10`): `Host`, `Port` (text), `Username`, `Password`, `Accounts` | host, port, user into `PlaylistServiceSettings`; never the password, not the accounts |
| `twitter-account.json` | `TwitterAccount` (`STFU.Lib.Twitter/Model/TwitterAccount.cs:15-18`): OAuth token and secret | never |
| `playlists.json`, `categories.json`, `languages.json` | YouTube caches | not imported: YouTube gives them again (as in the export, DEC Q80) |
| `standard-accounts.json`, `standard-categories.json`, `standard-languages.json` | the StandardUploader's own files (`STFU.Executable.StandardUploader/MainForm.cs:46-52`) | never: tokens and caches only |

Format facts that the mapping must handle:
- Enums are numbers (no `StringEnumConverter` in the source), except privacy
  and license in templates, written as `"public"`, `"unlisted"`, `"private"`
  and `"youtube"`, `"creativeCommon"`
  (`STFU.Lib.Youtube.Model/Helpers/EnumConverter.cs:46-58`).
- `DayOfWeek` is the .NET number (0 = Sunday), `TimeSpan` is `"hh:mm:ss"`.
- `DateTime` values carry the .NET kind: with an offset when local, without
  one when unspecified.
- Template ids are ints; a template with an id already in use gets the next
  free id on load (`STFU.Lib.Youtube.Automation/TemplateContainer.cs:36-45`);
  template 0 always stays (`TemplateContainer.cs:71`, `:81`).

### 1.2 Templates and directories

- Each old template becomes a stored `Template` of the default account, in
  file order. New ids are generated; a table old id -> new id serves the
  directories. `Category.Id` -> `categoryId`, `DefaultLanguage.Id` ->
  `defaultLanguage`; privacy and license by their texts; `IsEmbeddable` ->
  `embeddable`, `EnableExpertMode` -> `expertMode`, `MailTo` ->
  `notifications.mailReceiver`.
- The eight notification booleans (`Template.cs:167-181`) become the
  `desktop` and `mail` event sets.
- `PublishTimes`: day by the .NET number, time from the `TimeSpan`, skip days
  as they are, in list order. `PlannedVideos`: name and fields in file order.
- `NextUploadSuggestion` (`Template.cs:145-162`) is a wall-clock time: the
  date and time are kept, an offset is dropped (`LocalDateTime`).
- `CSharpPreparationScript`, `CSharpCleanUpScript` and
  `ReferencedAssembliesText` are C# and .NET assemblies; they cannot run
  in the Kotlin script host (DEC QL1). Proposal: keep them as text in the
  script fields, switch the template's expert mode off, and list the
  affected templates after the import, so the user rewrites them.
- `SendToPlaylistService`, `AccountId`, `PlaylistIdForService`,
  `PlaylistTitleForService` map to the playlist service fields as they are
  (placeholder, DEC Q52).
- Directories: `Fullname` -> `directory`, `Filter` -> `filterPatterns`,
  `Inactive`, `SearchRecursively` -> `recursive`, `SearchHidden` ->
  `includeHidden`, `SelectedTemplateId` -> the new template id,
  `MoveAfterUpload`, `MoveDirectoryPath` -> `moveTarget` (empty -> none),
  `SearchOrder` by number (`FoundFilesOrderByFilter.cs:5-12`: 0 name
  ascending ... 7 size descending, the same order as `SearchOrder`).
- Open point: template 0 of the old app is the standard template the user
  edits; the new app has an empty, unstored default (DEC QL13, Q24c).
  Proposal: import template 0 as an ordinary template, so directories that
  use it keep its values.

### 1.3 Queue and archive

- A queue job keeps its video details (`YoutubeVideo`: title, description,
  tags, category, language, license, privacy, publish time, embeddable,
  public stats, thumbnail, playlist), its `NotificationSettings`
  (`STFU.Lib.Youtube.Model/NotificationSettings.cs:7-16`) and
  `ShouldBeSkipped`. It gets the template of the directory that contains
  the file (DEC QL13), else none.
- The upload session is dropped: `UploadStatus.UploadAddress` and `LastByte`
  (`STFU.Lib.Youtube.Interfaces/Model/UploadStatus.cs:96-106`) belong to the
  old client and expire. So no resume data is created, and the embedded
  `Account` with its tokens (`YoutubeJob.cs:21`) is never read.
- States (`STFU.Lib.Youtube.Interfaces/Model/JobState.cs`): Successful ->
  archive entry; Canceled -> `CANCELED`; Error -> `ERROR` with
  `UPLOAD_FAILED` (the old `YoutubeError` text is not kept); NotStarted,
  Initializing, Running, Paused, Broke and QuotaReached -> `NOT_STARTED`.
- `PublishAt` with an offset becomes that instant; without one it is read in
  the system time zone.
- `archive.json` entries become archive entries (path; the template as
  above). The time is `UploadStatus.Finished` when set, else the time of
  the import.

### 1.4 How it runs

- One import use case behind an inbound port (permission
  `CHANGE_CONFIGURATION`), given the old `settings` folder. It reads the
  files with Jackson in a new adapter, maps them in the core, and writes
  everything through the repositories in one transaction (`TransactionPort`),
  into the single default account (spec/06 rule 11): the account gets the
  channel id, title and region of the first old account. The user signs in
  again; tokens are never imported.
- Only into an installation without templates, directories, queue or
  archive, so nothing is merged or duplicated. Unknown or unreadable files
  are reported and skipped, never guessed.
- The result lists the counts per kind and the templates whose scripts
  need rewriting. The old files are only read.

## 2. Moving from SQLite to PostgreSQL

The JSON export is not the way: it leaves out resume data and caches on
purpose (DEC Q80). The move copies the database itself.

- A one-off run (later a CLI command or a button in the first-run dialog):
  the app is started with the PostgreSQL settings of DEC Q75 and the path
  of the old SQLite file. No upload or AutoUploader runs during the move.
- Steps:
  1. Migrate both databases to the newest schema version with Flyway
     (SQLite gets its usual backup first, DEC Q72).
  2. Refuse unless every table of the PostgreSQL database is empty.
  3. Copy table by table in foreign key order (account, template and its
     child tables, watch_path, upload_job and its child tables including
     upload_resume, archive_entry, the caches, app_setting) in one
     PostgreSQL transaction, with the ids as they are. Plain SQL, the same
     portable subset as the repositories (DEC Q67).
  4. Set each identity sequence past the largest copied id
     (`setval(pg_get_serial_sequence(...), max(id))`): explicit ids do not
     move it (see the V1 schema comment).
  5. Compare the row counts of every table; on any difference roll back
     and report.
  6. Write `stfu.database.vendor=postgresql` into `database.properties`
     only after success. The SQLite file stays as it is, as a fallback.
- Resume data may move here: it never leaves the user's installation, and
  an interrupted upload can continue from PostgreSQL.
- Tests: the copy runs in an IT from a filled SQLite file into a
  Testcontainers PostgreSQL, then every repository contract reads the same
  data from both.
