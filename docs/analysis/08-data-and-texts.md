# 08 Data and German texts (step A8)

Source: legacy-csharp/ (read-only). Paths relative to it; Persistor =
STFU.Lib.Youtube.Persistor. Secrets: file:line only.

## 1. Data

### 1.1 JSON files of the old app

All files live in `./settings/` relative to the working directory, are
written with Newtonsoft.Json default settings (no type names, enums as
NUMBERS, DateTime as ISO 8601 with the local offset, TimeSpan as
`hh:mm:ss`), overwritten in place, and read at start (A1 P1, P2).

| File | Content (root) | Written when | Notes |
|---|---|---|---|
| accounts.json | `YoutubeAccount[]`: Id (channel id), Region, Title, Access[] {AccessToken, RefreshToken, TokenType, ExpirationDate, NextRefreshAllowed, HasSendMailPrivilegue, ClientId, plus computed IsExpired, RefreshAllowed} | sign-in, revoke | TOKENS in plain text (03 section 2.2) |
| templates.json | `Template[]`: Id, Name, Title, Description, Tags, ThumbnailPath (all expression text), Category {Id, Title}, DefaultLanguage {Id, Hl, Name}, Privacy, License, IsEmbeddable, PublicStatsViewable, NotifySubscribers, AutoLevels, Stabilize, ShouldPublishAt, PublishTimes[] {DayOfWeek (0 = Sunday), Time, SkipDays}, NextUploadSuggestion, AddToPlaylist, PlaylistId, PlannedVideos[] {Name, Fields {name: value}}, EnableExpertMode, CSharpPreparationScript, CSharpCleanUpScript, ReferencedAssembliesText, MailTo, 8 notification flags, SendToPlaylistService, AccountId (service account), PlaylistIdForService, PlaylistTitleForService | template window closed, video queued (suggestion), app close | Id 0 = default template; list order = UI order |
| paths.json | `Path[]`: Fullname, Filter, Inactive, SearchRecursively, SearchHidden, SelectedTemplateId, MoveAfterUpload, MoveDirectoryPath, SearchOrder (0-7) | paths window closed, app close | list order = tie-breaker (A5 2.1) |
| queue.json | `YoutubeJob[]`: Video {Path, Id, Title, Description, Tags[], ThumbnailPath, Category, DefaultLanguage, Privacy, License, IsEmbeddable, PublicStatsViewable, NotifySubscribers, AutoLevels, Stabilize, PublishAt, AddToPlaylist, PlaylistId, PlaylistServiceSettings {ShouldSend, TaskId, Host, Port, Username, PASSWORD, AccountId, PlaylistId, PlaylistTitle}, IsDirty, IsThumbnailDirty, UploadUri (unused)}, Account (whole account INCLUDING tokens), State (JobState 0-8), ShouldBeSkipped, Error (always null), NotificationSettings {8 flags, MailReceiver}, UploadStatus {Progress, CurrentSpeed, Started, Finished, UploadedDuration, RemainingDuration, UploadAddress (session URI), LastByte, State} | ONLY at normal app close | A4 2.1; secrets inside |
| archive.json | same as queue.json | archive operations, paths window closed, app close | same secrets |
| playlists.json | `YoutubePlaylist[]`: Id, Title, PublishedAt | start (refresh), "Playlists aktualisieren!" | cache |
| categories.json | `YoutubeCategory[]`: Id, Title | sign-in | cache, titles in the OS language |
| languages.json | `YoutubeLanguage[]`: Id, Hl, Name | sign-in | cache |
| autouploader.json | `AutoUploaderSettings`: ShowReleaseNotes | release notes window closed | the only setting saved |
| playlistservice.json | `PlaylistServiceConnection`: Host, Port, Username, PASSWORD, Accounts[] {id, title, channelId} | service window closed | design only in v1 |
| twitter-account.json | OAuthToken, OAuthTokenSecret, UserId, ScreenName | Twitter link | dropped, not imported |
| standard-accounts/-categories/-languages.json | StandardUploader stub | never (stub) | ignored |

Not saved anywhere: the end action, programs to wait for, the speed limit
and its unit, start-times dialog choices, the quota wait, the step
progress of a running job.

### 1.2 Proposed relational schema (input for A9 and the persistence steps)

Rules applied: spec/11 (portable types, Flyway per vendor, no secrets,
resume state not exported), spec/06 rule 5 (account reference on
account-owned tables, uniqueness per account), DEC QL12 (duplicate = path in
queue or archive), DEC Q1, SC decisions so far. Types are logical:
`id` = 64-bit integer surrogate key, `text`, `int`, `bool`, `instant` (UTC
timestamp), `local_time`, `local_date_time` (wall-clock time plus a stored
zone id where it matters). All tables have `created_at`/`updated_at`
instants unless noted. Names are proposals.

**account**: id, youtube_channel_id (unique), title, region,
has_mail_permission. Tokens: credential store entry per account id, never a
column. A single-account policy lives outside the schema (spec/06 rule 6).

**template**: id, account_id (FK), position, is_default (one per account,
replaces the magic id 0), name, title_expr, description_expr, tags_expr,
thumbnail_expr, category_id (text, YouTube id), default_language (text),
privacy (text enum), license (text enum), embeddable, public_stats_viewable,
notify_subscribers, auto_levels, stabilize, should_publish_at,
next_upload_suggestion (local_date_time + zone id), add_to_playlist,
playlist_id, expert_mode, preparation_script, cleanup_script, mail_to.
Unique (account_id, position).
- **template_notification**: template_id, event (found, started, finished,
  failed), desktop (bool), mail (bool). PK (template_id, event).
- **template_publish_time**: template_id, position, day_of_week (ISO 1-7),
  time_of_day (local_time), skip_days. PK (template_id, position): list
  order matters (A6 2.2).
- **template_extra_jar**: template_id, position, path (DEC QL2; global JARs
  in app_setting or a separate table, A9).
- **planned_video**: id, template_id, position, name; unique (template_id,
  name_key) with name_key = lowercased name.
- **planned_video_field**: planned_video_id, field_key (lowercased), value.
  PK (planned_video_id, field_key).
- **template_playlist_service** (placeholder, no UI): template_id PK,
  enabled, service_account_ref, playlist_id, playlist_title.

**watch_path** (AutoUploader entry): id, account_id (FK, derived from the
template and stored for scoping), template_id (FK), position, directory,
directory_key (normalized for comparison per OS, A5 2.3), filter_patterns,
inactive, recursive, include_hidden, search_order (text enum),
move_after_upload, move_target. Unique (account_id, directory_key).
Monitoring mode and miss counters (spec/07) are runtime state, optionally
a small **watch_path_status** table if they must survive restarts (A9).

**upload_job** (queue entry): id, account_id (FK), template_id (FK,
nullable for the empty default template), position, source (auto, manual,
archive), file_path, file_key (normalized), state (text enum: the old
states plus the resume states of spec/05), skipped, created_at,
started_at, finished_at, youtube_video_id, error_code, error_params
(message key data, no text), notified_flags (which once-per-job
notifications went out, SC15), completion_done (SC5).
Video metadata columns: title, description, category_id, default_language,
privacy, license, embeddable, public_stats_viewable, notify_subscribers,
auto_levels, stabilize, publish_at (instant + zone id), thumbnail_path,
add_to_playlist, playlist_id, move_target (copied from the path at creation,
nullable).
- **upload_job_tag**: job_id, position, tag.
- **upload_job_notification**: like template_notification plus
  mail_receiver on the job.
- **upload_step**: job_id, step (video, thumbnail, details, playlist,
  playlist_service), state, attempts, last_error_code, updated_at. PK
  (job_id, step). Holds the pipeline progress so a restart continues at the
  right step (fixes R2 of A4).
- **upload_resume** (never exported, never logged): job_id PK, resume_handle
  (opaque text), confirmed_bytes, file_size, file_mtime, session_started_at,
  updated_at. Written in the same transaction as each confirmed chunk
  (spec/05, spec/11).
- **upload_job_playlist_service**: job_id PK, task_ref (placeholder).

**archive_entry**: id, account_id (FK), file_path, file_key, title,
youtube_video_id (nullable for manual entries), source (uploaded, manual,
marked), archived_at. Unique (account_id, file_key). Duplicate check
(DEC QL12): a file_key present in upload_job or archive_entry of the account.
Successful jobs move here when they finish (SC7).

**youtube_playlist** (cache): account_id, playlist_id, title, published_at,
refreshed_at. PK (account_id, playlist_id).
**youtube_category** (cache): account_id, ui_language, category_id, title,
assignable, refreshed_at. PK (account_id, ui_language, category_id).
**youtube_language** (cache): ui_language, language_id, hl, name. PK
(ui_language, language_id). Not account-owned (same for everyone).

**app_setting**: key PK, value (text). Keys for: ui locale, show release
notes, watcher settings (polling interval, safety rescan interval, stability
period, ignore patterns), extra global JARs, playlist-service connection
placeholder (host, port, user; the password in the credential store).
The database choice itself is in the configuration file, not here
(spec/11).

Data not stored, as in the old app: end action, programs to wait for,
speed limit, start-times dialog choices. Whether any of these should be
remembered is a new feature (not proposed).

Portability: no vendor types (no JSONB, no arrays, no enums in SQL; enums as
text with a CHECK constraint where both vendors allow it); booleans as
BOOLEAN (SQLite stores 0/1); instants as ISO text in SQLite and TIMESTAMP in
PostgreSQL only if the data access layer maps both the same way (A9).

### 1.3 Importing the old JSON files (spec/11 open point, proposal)

- Read-only importer from a chosen old installation folder; everything goes
  to the single default account (spec/06 rule 11). Accounts.json gives only
  the channel id, title and region; tokens are NOT imported (LF 2), the user
  signs in again.
- templates.json, paths.json, playlists.json, categories/languages.json map
  directly. Template id 0 becomes is_default; SelectedTemplateId is mapped
  through the new ids; the C# scripts are imported as text but will not
  compile as Kotlin (DEC QL1): they are kept, marked, and shown to the user
  (A9 question how).
- queue.json: jobs are imported with their metadata and state reset to "not
  started"; the old session URI is not imported (sessions expire; resume
  handle format differs), so uploads start from the beginning. Embedded
  accounts and the playlist-service password are dropped.
- archive.json: file paths, titles and video ids become archive entries.
- autouploader.json: ShowReleaseNotes. twitter-account.json and
  playlistservice.json passwords: not imported.
- Enum numbers and the .NET DayOfWeek numbering (0 = Sunday) are mapped
  explicitly; local DateTimes with offsets become instants.

## 2. German texts

### 2.1 Inventory

The full list is docs/analysis/08a-texts-inventory.md (515 entries with
source file:line, view, v1 relevance and a proposed key). Summary:

| Group | Entries | In v1 |
|---|---|---|
| all collected | 515 | 409 |
| playlist service windows W15/W16 | 70 | no (design only) |
| UploaderControl (dead) | 17 | no |
| Twitter (hidden) | 9 | no |
| Updater helper status texts (W14) | 10 | depends on the install approach (A9) |
| by kind: designer labels, buttons and titles 322, list items 46, tooltips 28, message box texts and captions 43, code-set status texts 63, tray balloon titles and texts 9, mail subjects 4 | | |

Observations for the bundles:
- Many texts are composed with string interpolation and Environment.NewLine
  (for example "Länge Titel: {0} / {1} Zeichen", "Lade {0} hoch: {1} %",
  "Bisher benötigt: {0}, verbleibende Zeit: {1}, Geschwindigkeit: {2}").
  In bundles they become single MessageFormat patterns; durations, sizes and
  speeds become locale-aware formatted arguments (spec/12), not
  hand-built strings such as `hh\:mm\:ss` or "MB/s".
- Some sentences are assembled from parts (prefix + list, for example
  "Bitte überprüfe folgende Felder: {1}" with a comma-joined German field
  list, or the tags warning). Each must become one pattern with a list
  argument.
- Plurals are not handled anywhere ("Zeichen" is used for 1 too). Use
  MessageFormat choice/plural patterns where a count is shown.
- Duplicates: the same text appears in several places ("Abbrechen" 9  times, "Kein Account verbunden!", "Wirklich löschen?"). Use shared keys
  under `common.` for generic button texts, but keep view keys for
  sentences so translators see context.
- Inconsistent texts to fix while porting: privacy "Nicht sichtbar" (W6)
  vs "Nicht gelistet" (C3, mail); "Programmenden abwarten"; typos such as
  "nicht eingestellen Pfade", "Sicherungkopie", "nächsen", "Beim nächsten
  Start anzeigen" bound to a checkbox named "disable".
- Symbols used as button texts ("+", "x", "-", "↑", "↓", "⁂", "T",
  "[...]") need tooltips with real text in the new UI (accessibility); the
  old app has tooltips for most of them.
- Technical names inside texts ("Youtube", "AutoUploader", "C#",
  "Assemblies") change with the port ("YouTube", "Kotlin", "JARs").

### 2.2 Proposed key scheme

`<area>.<view or feature>.<element>[.<variant>]`, lowerCamelCase segments,
ASCII only; German in the base bundle `messages.properties` (UTF-8).

| Area | Use | Examples |
|---|---|---|
| `view.<view>` | texts of one FXML view or component; `<view>` from 02-ui.md names | `view.main.tab.queue`, `view.templates.publish.addTime`, `view.uploadItem.action.pause`, `view.videoDetails.title.counter` |
| `dialog.<feature>` | confirmations and message boxes (title + text) | `dialog.queue.clear.title`, `dialog.queue.clear.text` |
| `status.<feature>` | state texts shown for core states | `status.job.paused`, `status.job.retryIn` (with a duration argument), `status.autoUploader.running` |
| `error.<code>` | core error codes translated by the UI (spec/12: core returns keys) | `error.youtube.quotaExceeded`, `error.auth.required`, `error.template.unclosedBlock` |
| `notification.desktop.<event>.title/.text` | tray texts | `notification.desktop.found.title` |
| `mail.<event>.subject/.body.*` | mail texts (sent through a port, ADD 7) | `mail.failed.subject` |
| `enum.<type>.<value>` | display names of enums | `enum.privacy.unlisted`, `enum.searchOrder.sizeDesc`, `enum.endAction.shutdown` |
| `format.<kind>` | patterns that cannot come from java.time/NumberFormat alone | `format.speed`, `format.remaining` |
| `script.<item>` | descriptions of built-in functions and constants shown in the editor (spec/12: API names stay English) | `script.function.findNumber.description`, `script.constant.fileext.description` |
| `common.<word>` | generic buttons | `common.ok`, `common.cancel`, `common.save` |
| `app.<item>` | app name, window title with version, help menu link labels | `app.title` |

The keys in 08a are mechanical (`view` area omitted, old control names)
and are mapped to this scheme when each view is built; the tests of
spec/12 then enforce completeness.

### 2.3 Texts outside the inventory

| Text | Where | Handling proposal |
|---|---|---|
| mail bodies (4 HTML templates) | STFU.Lib.MailSender/Generator/*.cs, quoted in 07 section 1.4 | one HTML template per event with `mail.<event>.body.*` keys for the sentences; values escaped (SC15) |
| browser page after sign-in: "Die Anmeldung wurde durchgeführt, du kannst diesen Browser-Tab nun schließen." | STFU.Lib.GUI/Tools/HttpServer.cs:38 | key `view.signIn.browserDone` (served by the OAuth receiver; the library's receiver page must be customizable, verify in A9) |
| help text "Verwendbare Variablen" | AU Forms/TemplateForm.resx (globalVarsFctb.Text) | `script.constant.*` keys; fix the fileext example (SC9) |
| German doc comments of the standard functions shown read-only in W6 | Programming/StandardFunctions.cs | `script.function.*` keys |
| default header comments of the preparation, cleanup and assembly scripts | Templates/Template.cs | new default script texts for Kotlin, from keys, inserted when a template is created (user content afterwards) |
| release notes | AU ReleaseNotes.rtf (cumulative, German) | a separate localized resource per release, not a bundle key (format: A9) |
| fallback category and language names (14 + 80, German) | Youtube.Services/YoutubeCategoryService.cs, YoutubeLanguageService.cs | data from YouTube in the UI language (`hl`); fallback list only if still needed (A9) |
| window title "Strohis Toolset Für Uploads - AutoUploader v{0} [BETA]" | MainForm | `app.title` with version argument |
| help menu URLs (forum threads, Discord, Twitter, privacy policy, tutorial playlist, download page) | MainForm.cs:937-969, :1094, :1322 | URLs in configuration, labels as keys; which links stay is the owner's call (Twitter link at least goes) |
| Updater helper messages | STFU.Executable.Updater | in 08a (W14), final form per A9 |
