# Legacy findings (from reading legacy-csharp/)

Status: a first read of the source, done before the analysis steps. It is a
starting point, not the final analysis. Steps A1-A6 must VERIFY every item
against the code, correct mistakes and extend it. Items marked (verify) were
not fully checked. Paths are relative to legacy-csharp/.

Technical notes about the source:
- .NET Framework 4.6.1, Windows Forms. Files are UTF-8 with BOM and CRLF line
  endings (strip \r when grepping or diffing).
- Secrets were removed from the copy (see "Secrets"). Never print, copy or
  log credentials. If you find one, report only file:line.

## 1. Solution layout
(A1: verified and corrected in analysis/01-features.md sections 1-4. Gmail does
not use Google.Apis; the StandardUploader and Lib.Interfaces are not in the
solution.)
- Executables: STFU.Executable.AutoUploader (the main app),
  STFU.Executable.StandardUploader (a separate, simple window, one MainForm),
  STFU.Executable.Updater (the Updater, automatic update).
- Libraries: Common, GUI, Interfaces, MailSender, Playlistservice, Twitter,
  Updater, Youtube, Youtube.Automation (+ .Interfaces), Youtube.Model,
  Youtube.Persistor, Youtube.Services, Youtube.Interfaces.
- Packages (from packages.config): Roslyn C# scripting 1.3.2, Newtonsoft.Json,
  log4net, WindowsAPICodePack (taskbar), FastColoredTextBox (script editor),
  ImageProcessor (+ WebP plugin), MimeKit + BouncyCastle, Google.Apis
  (Gmail, Drive), CoreTweet.
- STFU-Design.pdf in the root is a design document. Read it in A1.

## 2. Secrets (important)
- Hard-coded in STFU.Lib.Youtube.Model/YoutubeClientData.cs (Google OAuth
  client, YouTube API key, Twitter OAuth consumer credentials, updater API
  key) and in STFU.Executable.StandardUploader/MainForm.cs (Google OAuth
  client). They are now redacted in this copy.
- The original repository is public, so treat those values as compromised.
- The old app logs secrets at debug level: access tokens (AccountPersistor)
  and the playlist-service password (Playlistservice clients). The new app
  must never log tokens, passwords, client secrets or resume handles.
- Tokens are stored as plain JSON (./settings/...). The new app uses the
  credential store instead. Old tokens are not imported; users sign in again.
- PlaylistServiceForm.cs sends the OAuth client secret and an auth code to the
  external playlist service. Decide in the open questions whether the
  feature stays (see 8).

## 3. Upload pipeline and job states
- Upload is a pipeline of steps per job (STFU.Lib.Youtube/Upload/JobUploader.cs,
  Upload/Steps/): VideoUploadStep, ThumbnailUploadStep, AddToPlaylistStep,
  SendToPlaylistServiceStep, ChangeVideoDetailsStep. Wrapped by
  RetryingUploadStep and ThrottledUploadStep (bandwidth limit).
- Job states: NotStarted, Running, Successful, Error, Broke, QuotaReached.
  UploadStatus holds progress, speed, started/finished, remaining time,
  upload address, last byte, current step, state, wait time.
- Editing a job's details after the upload re-runs the relevant steps
  (change details, thumbnail, playlist). (verify)
- Retry: up to 10 attempts, 90 seconds wait (counter resets when progress is
  made). When the quota is reached, the job waits until 09:00 local time the
  next morning plus a random number of minutes. (Reading: this matches
  midnight Pacific time for a German user. Verify, and design it with an
  explicit time zone.)
- Bandwidth limit: setting "limit upload speed per job to N KB/s"
  (YoutubeUploader.LimitUploadSpeed, UploadLimitKByte, ThrottledReadStream).
  Whether uploads run in parallel needs checking (verify).
- Upload parameters the old app sets when it starts a video upload: part
  snippet,status,contentDetails; autoLevels, notifySubscribers, stabilize.

## 4. Resume behavior (input for A4)
- The old app stores the resumable session address (UploadStatus.UploadAddress)
  and the last confirmed byte with the job. Whether both survive an
  application restart in the jobs JSON needs checking (verify).
- To resume it sends a status request with Content-Range "bytes */<size>" and
  reads the Range header of the answer to learn how many bytes arrived.
- If the session is not found (404) or the status request fails, it restarts
  the upload from byte 0.
- The old app does NOT check that the file is unchanged, and has no explicit
  handling for "finished on the server but the result was lost". These are
  deliberate improvements in the new spec. Flag them as differences.

## 5. AutoUploader and directory monitoring
- Monitoring uses .NET FileSystemWatcher (Created, Changed, Renamed) per
  configured path (STFU.Lib.Youtube.Automation/Internal/Watcher/
  DirectoryWatcher.cs). There is no overflow handling and no periodic rescan.
- The initial scan uses Internal/FileSearcher.cs. Videos are recognized by file
  extension (STFU.Lib.Common/IsVideoAnalyzer.cs). Files whose name starts
  with an underscore are ignored.
- I found no explicit "file is complete / writable" check. A found file is
  queued immediately. The upload opens the file with FileMode.Open and the
  retry logic covers locked or growing files. (verify) The new spec's explicit
  readiness check and stability period are a deliberate difference.
- Duplicate protection is by full path (case-insensitive) against the current
  queue and an archive of registered jobs. It is not size/mtime based. There
  is a list of "videos that should not be uploaded" and an "ignore path" flag
  (ObservationConfiguration.IgnorePath).
- Per-path configuration (Paths/Path.cs): filter (semicolon-separated file
  patterns), full name, inactive, search hidden, search recursively, selected
  template (exactly ONE per path), move after upload (+ target directory),
  search order (8 orderings, FoundFilesOrderByFilter).
- Template selection: the path whose location is closest to the file (Path
  GetDifference) and whose filter matches wins. If no path matches, an empty
  default template is used. This answers the open "which template" and "no
  match" questions with the old behavior. The owner must confirm.
- After upload (AutomationUploader.cs): optional move of the file to the
  configured directory (name collisions get a number like " (2)"), the
  template's cleanup script runs, an upload-completed action is triggered.
- Run control: "end after upload" actions, one of which shuts the PC down
  (MainForm.cs runs shutdown.exe -s -t 60, Windows only), and "wait for
  programs to end" (watched OS processes, ProcessList). Also a dialog to set
  start times (ChooseStartTimesForm) before starting the AutoUploader.

## 6. Templates and scripts
- ITemplate fields (STFU.Lib.Youtube.Automation.Interfaces/Model/ITemplate.cs):
  title, description, tags, thumbnail path, category, default language,
  license, privacy, embeddable, public stats viewable, auto levels, stabilize,
  notify subscribers, publish times (weekday/time/skip days), should-publish-at,
  next upload suggestion, add to playlist (+ playlist id), playlist-service
  fields, planned videos, expert mode flag, C# preparation script, C# cleanup
  script, referenced assemblies, mail receiver, notification flags.
- Scripting is Roslyn scripting (CSharpScript), not reflection
  (Programming/ExpressionEvaluator.cs, ScriptType.cs, StandardFunctions.cs).
- Template text fields contain two kinds of placeholders:
  - simple placeholders <fieldname>, replaced by values of the planned video,
  - C# blocks delimited by <<< ... >>>, evaluated and converted to text.
- Predefined constants: file, filename, fileext, filenameext, folder,
  foldername, template. Standard functions: ReadFile, FindNumber,
  RemoveLeadingZeros. Default usings: System, collections, IO, text, threading.
- A preparation script runs before evaluation, a cleanup script after the
  upload. Users can reference extra assemblies.
- Compile or runtime errors are swallowed and give an empty result. The new
  app must report them instead (deliberate difference).
- "Planned videos": per template, named entries with custom field values.
- Publish scheduling (PublishTimeCalculator, PublishTime, NextUploadSuggestion):
  weekday/time slots, skip days, custom start date and start day index per
  path configuration, private upload override. The result is the video's
  publish-at time.
- Templates also carry notification settings (see 7).

## 7. Other features found
- Notifications: four events (video found, upload started, finished, failed),
  each as desktop balloon tip and/or mail. Mail is sent through the Gmail API
  with the user's own account (STFU.Lib.MailSender, German mail texts in
  Generator/). Receiver address is configurable.
- Taskbar progress: WindowsAPICodePack TaskbarManager (state Normal, value on a
  scale of 10000) in MainForm.cs. The spec's taskbar section matches this.
- Thumbnails: STFU.Lib.Common/ThumbnailLoader.cs loads and resizes images
  (ImageProcessor, high-quality bicubic).
- Twitter: connecting an account (OAuth 1.0a PIN flow), stored in
  ./settings/twitter-account.json. I found no code that posts tweets (verify).
- Updater (Automatic Update; never call it "auto-updater", that is confusable with the AutoUploader): STFU.Executable.Updater and STFU.Lib.Updater check a version and
  download the update through the Google Drive API. A startup setting shows
  release notes after an update.
- Playlists: the app lists the user's YouTube playlists, can add videos to a
  playlist after upload, and can send the task to an external "playlist
  service" (STFU.Lib.Playlistservice: AccountClient, TaskClient,
  VersionClient, basic-auth user and password, AuthCode). (verify what the
  service does)
- Code editor for scripts uses FastColoredTextBox.
- Categories and languages are loaded from YouTube and cached
  (CategoryPersistor, LanguagePersistor).
- Logging: log4net to a log directory, "open log directory" menu entry.
  Exception files are deleted after 14 days.
- Command line: the AutoUploader looks at one startup argument (showing
  release notes). Check Program.cs for anything else (verify).
- Main window menu (German): file, templates, paths, playlists,
  playlist service, YouTube account, Twitter account, queue, archive
  ("delete from archive", "move to queue"), help/support, release notes.

## 8. Persistence (why data was lost)
- Data is stored as JSON files in ./settings/ (jobs, accounts, templates,
  paths, playlists, categories, languages, settings, Twitter account).
- Files are overwritten in place with a StreamWriter, without a temporary
  file or atomic replace (for example JobPersistor.Save). A crash while
  writing can destroy the file. This explains the reported data loss.
- Exceptions while saving are caught and only logged.

## 9. Differences from docs/spec to confirm with the owner
| Topic | Spec says | Old app | Proposal |
|---|---|---|---|
| Scripting | user C# code via reflection | Roslyn scripts, <field> and <<< >>> placeholders, prep and cleanup scripts, extra assemblies | keep the placeholder syntax, Kotlin code blocks, decide on assemblies |
| Template selection | "most suitable", unclear | closest matching path, default template if none | adopt old behavior |
| Readiness check | explicit check and stability period | none (retry covers it) | keep spec (improvement) |
| Duplicate protection | path, size, mtime | path against queue and archive | decide |
| Resume | session handle, fingerprint, finished-detection | session address and last byte, restart on failure | keep spec (improvement) |
| Account of a template | template belongs to an account | single account | keep spec (new design) |
| Features not in spec | - | scheduling, post-upload move, notifications (desktop and Gmail), playlists, playlist service, Twitter, bandwidth limit, end actions, process watching, updater, StandardUploader, thumbnails | decide per feature |
