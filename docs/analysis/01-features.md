# 01 Features, classes, dependencies (step A1)

Source: legacy-csharp/ (read-only). Paths are relative to it. Line numbers
refer to the files with \r stripped. Secrets are never quoted, only file:line.

## 1. Verification of LF section 1 (solution layout)

| LF statement | Result | Evidence |
|---|---|---|
| Three executables: AutoUploader, StandardUploader, Updater | Correct, with a big caveat: the StandardUploader and STFU.Lib.Interfaces are NOT in STFU.sln. Only 15 projects are in the solution. | STFU.sln |
| StandardUploader is "a separate, simple window" | It is an unfinished stub that does not compile against the current libraries: it uses a class AddAccountForm that does not exist (the GUI library has AddYoutubeAccountForm), its PropertyChanged handler throws NotImplementedException, and the window has no control to add videos. Last touched in May 2020 (file dates). Detail in A2. | StandardUploader/MainForm.cs:60, :69 |
| Library list | Correct, plus: STFU.Lib.Interfaces (3 interfaces, targets .NET 4.5.2, referenced by no project, dead code) and STFU.Lib.Youtube.Utils (empty folder, no project file). | csproj files |
| Packages: Roslyn 1.3.2, Newtonsoft.Json, log4net, WindowsAPICodePack, FastColoredTextBox, ImageProcessor (+WebP), MimeKit + BouncyCastle, CoreTweet | Correct. Exact versions in section 4. Also the "OAuth" 1.0.3 package (Twitter) and the Microsoft.IdentityModel/JWT packages pulled in by Google.Apis. | packages.config |
| Google.Apis (Gmail, Drive) | WRONG for Gmail. Google.Apis (1.54.0) is used only for Drive v3, only by STFU.Lib.Updater (version check and download). Gmail is sent through a hand-written HTTP call to the Gmail REST API; MimeKit only builds the MIME message. | Lib.Updater/packages.config, Lib.MailSender/MailSender.cs:31 |
| .NET Framework 4.6.1, Windows Forms | Correct. AutoUploader also references PresentationFramework (WPF) and System.Web. Visual Studio 2017 solution. | csproj, STFU.sln |
| STFU-Design.pdf is a design document | It is a 10-slide user guide and data-privacy sheet for v0.7.0, not an architecture document. See section 5. | STFU-Design.pdf |

Corrections to other LF sections found on the way (details belong to later
steps, which must still verify them):
- LF 3: JobState has nine values: NotStarted, Initializing, Running,
  Successful, Error, Canceled, Paused, Broke, QuotaReached. The six states
  listed in LF are those of UploadStepState (Interfaces/Model/JobState.cs,
  Interfaces/Model/Enums/UploadStepState.cs). (A4)
- LF 7 Twitter: posting code exists. The "disconnect Twitter" menu handler
  posts a fixed German test tweet and calls the Twitter Ads API to list
  scheduled tweets (AutoUploader/Forms/MainForm.cs:1290-1300,
  Lib.Twitter/CoreTweetTest.cs:12, Lib.Twitter/TwitterAccountConnector.cs:113).
  The whole Twitter menu is hidden (MainForm.Designer.cs:269). Twitter is
  dropped (DEC), so this is informational only.
- LF 7 main menu: the visible menu is Datei (Beenden), Verwalten
  (Youtube-Account, Templates, Pfade, Playlists, Playlistservice) and
  Hilfe / Support. "Twitter-Account" is hidden. Queue and archive are tabs,
  not menus. (A2)
- LF 7 thumbnails: ThumbnailLoader is used only for display (queue entries)
  and for inline images in notification mails (192x108, PNG, base64). The
  thumbnail upload sends the file unchanged (Lib.Common/ThumbnailLoader.cs,
  Lib.Youtube/Upload/Steps/ThumbnailUploadStep.cs). A missing thumbnail shows
  the embedded image Kein-Thumbnail.png.
- LF 7 logging: the log is logs\stfu.log (log4net, daily roll, 14 backups,
  level INFO, also to console). The "14 days" deletion is a separate cleanup
  of an old errors\ folder (exception files from older versions); the
  folder is removed when it is empty (AutoUploader/Program.cs:25,
  log4net-stfu.config). The Updater logs to updaterlogs\updater.log.
- LF 5 bandwidth: the UI offers kByte/s, MByte/s, GByte/s, TByte/s; the
  value is multiplied by 1000^(index+1) and stored in UploadLimitKByte
  (MainForm.cs:1159-1164). The unit naming needs checking in A4.

## 2. Feature inventory

Main app = STFU.AutoUploader.exe, window title "Strohis Toolset Für Uploads -
AutoUploader v0.7.0 [BETA]" (AssemblyVersion 0.7.0). v1 column: status per
docs/DECISIONS.md. Step: analysis step that documents the details.

| # | Feature | Main legacy classes | v1 | Step |
|---|---|---|---|---|
| F1 | Google sign-in (OAuth, browser + local HTTP receiver), revoke access, channel link in the status bar, single account | AddYoutubeAccountForm, HttpServer, YoutubeAccountCommunicator, YoutubeAccountService, AccountPersistor | yes | A3 |
| F2 | Optional Gmail permission at sign-in (checkbox "Mailversand aktivieren") | AddYoutubeAccountForm, GoogleScope.SendMail | yes | A3 |
| F3 | Upload queue: add videos manually (multi-select, per-video form with tabs general / notifications / playlists), reorder, start, pause, resume, skip, reset, cancel, edit details, remove | AddVideosForm, EditVideoForm, EditVideoGrid, JobQueue, JobControl, YoutubeUploader, YoutubeJobContainer | yes | A2, A4 |
| F4 | Upload pipeline per job: video upload (resumable), thumbnail, add to playlist, send to playlist service, change details; retry, quota wait, throttling | JobUploader, *UploadStep, RetryingUploadStep, ThrottledUploadStep, ThrottledReadStream, QuotaProblemHandler | yes (playlist-service step disabled) | A4 |
| F5 | Edit a job's details during or after upload; changes are applied after the upload ends (tags are not watched, see 7) | JobUploader, ChangeVideoDetailsStep, EditVideoForm | yes | A4 |
| F6 | Upload speed limit per job, with unit selector | YoutubeUploader.LimitUploadSpeed / UploadLimitKByte | yes | A4 |
| F7 | AutoUploader: watched paths with filter, recursive, hidden, inactive, search order, move after upload; initial scan + FileSystemWatcher; underscore ignore | AutomationUploader, PathContainer, Path, PathForm, FileSearcher, DirectoryWatcher, IsVideoAnalyzer | yes | A5 |
| F8 | Template selection by closest path, default template (id 0) | ObservationConfiguration, Path, TemplateContainer | yes | A5 |
| F9 | Archive of uploaded jobs (tab), "videos that should not be uploaded" (tab), remove from archive, move back to queue | MainForm, JobPersistor (archive.json) | yes | A5 |
| F10 | Start AutoUploader now, or "set times and start" (per-path start dates) | MainForm, ChooseStartTimesForm, ChooseSingleStartTimeControl, ChooseMultipleStartTimesScrollControl | yes | A5, A6 |
| F11 | End action after the queue: do nothing, close app, shut down PC (shutdown.exe -s -t 60) | MainForm.watchingTimer_Tick | yes, all OS | A5 |
| F12 | Wait for chosen programs to end before the end action | ProcessList, ProcessForm | yes, all OS | A5 |
| F13 | Templates: metadata fields, <field> placeholders, <<< C# >>> blocks, preparation and cleanup scripts, extra assemblies, standard functions, script editor (FastColoredTextBox) | Template, TemplateForm, TemplateVideoCreator, ExpressionEvaluator, StandardFunctions, AssemblyNameResolver, ScriptType | yes (Kotlin) | A6 |
| F14 | Planned videos per template | PlannedVideo, AddPlannedVideoForm | yes | A6 |
| F15 | Publish scheduling: weekday/time slots, skip days, next upload suggestion, private override | PublishTime, PublishTimeCalculator | yes | A6 |
| F16 | Notifications: video found, upload started, finished, failed; desktop balloon and/or Gmail mail; receiver per template | MainForm (notifyIcon), MailSender, *MailGenerator, NotificationSettings | yes | A7 |
| F17 | Playlists: load the channel's playlists ("Playlists aktualisieren!"), also reloaded at every start; add video to playlist | RefreshPlaylistsForm, YoutubePlaylistCommunicator, PlaylistPersistor, AddToPlaylistStep | yes | A3 |
| F18 | External playlist service: connection, accounts, tasks | Lib.Playlistservice, PlaylistServiceForm, AddOrUpdateTaskForm, SendToPlaylistServiceStep | design only | A7 |
| F19 | Categories and languages loaded from YouTube and cached | LanguageCategoryLoader, YoutubeCategoryService, YoutubeLanguageService, Category/LanguagePersistor | yes | A3 |
| F20 | Updater (Automatic Update): check on every start, download zip from a public Google Drive folder, separate stfu-updater.exe replaces files and restarts the app | Lib.Updater, AutoUploader/Forms/UpdateForm, Executable.Updater | yes | A7 |
| F21 | Release notes window (ReleaseNotes.rtf) after an update or on request, "show again" setting | ReleaseNotesForm, AutoUploaderSettings | yes | A7 |
| F22 | Taskbar progress | MainForm (TaskbarManager) | yes | A5 |
| F23 | Help menu: links to forum threads, Discord, download page, tutorial playlist, privacy policy, "Neue Funktionen" (release notes), open log directory | MainForm | yes (texts and links: A8) | A2 |
| F24 | Logging and old exception file cleanup | Program, log4net configs | yes | A9 |
| F25 | Close confirmation while uploading; on close: successful jobs move to the archive, running jobs are reset, everything is saved | MainForm.MainFormFormClosing | yes | A4, A5 |
| F26 | Twitter account link (hidden menu) | Lib.Twitter, AddTwitterAccountForm | dropped | - |
| F27 | StandardUploader | Executable.StandardUploader | see Q1 | A2 |

Data files, all relative to the working directory (./settings/): paths,
templates, accounts, categories, languages, autouploader (only the
ShowReleaseNotes flag), queue, archive, playlists, playlistservice,
twitter-account (.json each). The end action and the speed limit are not
saved; they reset at every start (MainForm.cs:737, :739). (A8)

## 3. Classes per project

Lines = C# lines without designer files.

| Project | Lines | Role | Types |
|---|---|---|---|
| Executable.AutoUploader | 4746 | WinForms main app | Program, MainForm, TemplateForm, PathForm, AddPlannedVideoForm, ChooseStartTimesForm, ProcessForm, PlaylistServiceForm, AddOrUpdateTaskForm, RefreshPlaylistsForm, ReleaseNotesForm, UpdateForm; controls UploaderControl, ChooseSingleStartTimeControl, ChooseMultipleStartTimesScrollControl |
| Executable.StandardUploader | 223 | stub, not in solution | Program, MainForm |
| Executable.Updater | 314 | stfu-updater.exe | Program, UpdateForm, Updater |
| Lib.Common | 158 | helpers | IsVideoAnalyzer, ThumbnailLoader |
| Lib.GUI | 1999 | shared WinForms parts | JobQueue, JobControl, JobChangedArgs, JobChangedType, EditVideoGrid, MenuButton, AddVideosForm, EditVideoForm, SelectTemplateDialog, AddYoutubeAccountForm, AddTwitterAccountForm, HttpServer (OAuth redirect receiver) |
| Lib.Interfaces | 24 | dead, not in solution | IUploader, IAccount, IVideo |
| Lib.MailSender | 516 | Gmail notifications | MailSender, RawMail, IMailGenerator, NewVideoFound/UploadStarted/UploadFinished/UploadFailedMailGenerator |
| Lib.Playlistservice | 498 | external playlist service client | AbstractClient, AccountClient, TaskClient, VersionClient, Utils, PlaylistServiceConnection(Container), Account, AuthCode, Task, TaskOrder, TaskOrderDirection, TaskState |
| Lib.Twitter | 249 | Twitter link | TwitterAccountConnector, TwitterAccount(Container), CoreTweetTest |
| Lib.Updater | 311 | update check and download | Updater, IUpdater, VersionChecker, Downloader, UpdateInformation |
| Lib.Youtube | 2464 | uploader and containers | YoutubeUploader, YoutubeJob, YoutubeJobContainer, JobUploader, steps (Abstract, VideoUpload, ThumbnailUpload, AddToPlaylist, SendToPlaylistService, ChangeVideoDetails, Retrying<T>, Throttled), ThrottledReadStream, YoutubeError, LanguageCategoryLoader, Youtube{Account,Category,Client,Language,Playlist}Container, YoutubeClientCommunicator |
| Lib.Youtube.Automation | 2590 | AutoUploader core, templates, scripting | AutomationUploader, PathContainer, Path, TemplateContainer, Template, ObservationConfiguration, PlannedVideo, PublishTime, PublishTimeCalculator, TemplateVideoCreator, VideoInformation, FileSearcher, DirectoryWatcher, ProcessList, ExpressionEvaluator, StandardFunctions, ScriptType, AssemblyNameResolver |
| Lib.Youtube.Automation.Interfaces | 243 | interfaces | IAutomationUploader, IPathContainer, IProcessList, ITemplateContainer, IObservationConfiguration, IPath, IPlannedVideo, IPublishTime, ITemplate, FoundFilesOrderByFilter, JobEventArgs |
| Lib.Youtube.Interfaces | 1365 | interfaces, enums, events | IYoutube* interfaces, UploadStatus, JobState, enums (FailureReason, GoogleScope, License, PrivacyStatus, RunningState, UploaderState, UploadObject, UploadProgress, UploadStepState, YoutubeRedirectUri), event args and handlers |
| Lib.Youtube.Model | 1278 | models, JSON DTOs | YoutubeAccount, YoutubeAccountAccess, YoutubeClient, YoutubeClientData (secrets, redacted), YoutubeVideo, YoutubePlaylist, YoutubeCategory, YoutubeLanguage, NotificationSettings, Serializable/* DTOs, ConcreteTypeConverter, EnumConverter, EnumHelper |
| Lib.Youtube.Persistor | 1248 | JSON persistence | one *Persistor per data file, AutoUploaderSettings |
| Lib.Youtube.Services | 1372 | hand-written HTTP to Google | WebService, HttpWebRequestCreator, YoutubeAccountCommunicator, YoutubeAccountService, YoutubeCategoryService, YoutubeLanguageService, YoutubePlaylistCommunicator, QuotaProblemHandler, QuotaError*, YoutubeAccountAccessExtension |
| Lib.Youtube.Utils | 0 | empty folder | - |

Total: 19,598 lines of C# without designer files.

## 4. External dependencies

NuGet packages (packages.config):

| Package | Version | Used by | Purpose |
|---|---|---|---|
| log4net | 2.0.12 | almost all | logging |
| Newtonsoft.Json | 13.0.1 | most libraries | JSON persistence and API DTOs |
| Microsoft.CodeAnalysis.CSharp.Scripting (+ Common, Scripting.Common, Analyzers, System.* facades) | 1.3.2 | Lib.Youtube.Automation | user C# scripts |
| FCTB (FastColoredTextBox) | 2.16.21.0 | AutoUploader | script editor with highlighting |
| Microsoft-WindowsAPICodePack-Core / -Shell | 1.1.3.3 | AutoUploader | taskbar progress |
| ImageProcessor / .Plugins.WebP | 2.7.0.100 / 1.2.0.100 | Lib.Common | load and scale thumbnails (incl. WebP) |
| MimeKit / BouncyCastle | 2.3.1 / 1.8.5 | Lib.MailSender | build MIME mails |
| Google.Apis, .Auth, .Core, .Drive.v3 (+ IdentityModel, JWT, Cryptography.Pkcs) | 1.54.0 | Lib.Updater | list and download update files from a public Drive folder with an API key |
| CoreTweet / OAuth | 1.0.0.483 / 1.0.3 | Lib.Twitter | Twitter (dropped) |

.NET framework and OS APIs that matter for porting: Windows Forms, WPF
PresentationFramework reference, System.Web, HttpListener (OAuth redirect),
FileSystemWatcher, NotifyIcon balloon tips, Process (start URLs, explorer.exe
logs, shutdown.exe, process list), fusion.dll P/Invoke for GAC assembly lookup
(AssemblyNameResolver.cs:58, Windows only), HttpWebRequest for all Google and
playlist-service calls.

External services: YouTube Data API v3 (OAuth endpoints, channels, videos,
resumable upload, thumbnails, playlists, playlistItems, videoCategories,
i18nLanguages), Gmail API messages.send, Google Drive API v3 (Updater), the
external playlist service (address from its connection settings, A7),
Twitter API and Ads API (dropped). OAuth scopes are in
Interfaces/Model/Enums/GoogleScope.cs (A3).

Hard-coded secrets: Lib.Youtube.Model/YoutubeClientData.cs:5-15 and
StandardUploader/MainForm.cs:38 (redacted). The Gmail call passes the
OAuth client secret as the "key" query parameter (MailSender.cs:31); the new
app must not do that.

## 5. STFU-Design.pdf

A 10-slide English user guide and data-privacy sheet for v0.7.0 [BETA]
(created 2023-04-02), probably written for Google's OAuth app review. It
contains no architecture. What it adds beyond the source:

- Install: Windows 7 or newer, .NET 4.6.1, download a zip from a public
  Google Drive folder, unzip, run STFU.AutoUploader.exe. Uninstall = delete
  the folder and the zip. No installer. Install folder contents: lib, logs,
  settings, stfu.old, updaterlogs, log4net configs, ReleaseNotes.rtf, exe,
  exe.config, pdb. "stfu.old" (left by the Updater) needs checking in A7.
- Privacy statement: the app is local, not a cloud service. All user data is
  in the "settings" folder; deleting it deletes all user data. It talks only
  to YouTube (upload, read channel for the name in the status bar, read
  playlists, read videos before edit, edit only videos it uploaded, add
  uploaded videos to playlists), Gmail (mail on upload prepared / started /
  succeeded / failed, optional) and Google Drive (automatic update check,
  download and install on every start). It does not mention the playlist
  service or Twitter. Input for the new app's privacy text and for A3
  ("read videos before edit" must be verified in the code).
- Sign-in: Verwalten > Youtube-Account > "Anmelden mit Google" opens a
  dialog with the auth link; an optional checkbox "Mailversand aktivieren
  (=> NUR Mailversand, Postfach NICHT lesbar)" adds the Gmail send scope.
  "Verbindung lösen" revokes access.
- Main window (screenshots, input for A2): tabs "Warteschlange", "Zu
  überwachende Pfade", "Videos, die nicht hochgeladen werden sollen"; box
  "Automatischer Videoupload" with a split button "Sofort starten!"; queue
  with "+" and "x" buttons; bottom bar with "Uploadgeschwindigkeit pro Job
  limitieren auf: [n] [unit]", "Am Ende: [action]", "Programmenden abwarten
  [...]", queue state text and "Start!"; status bar "Youtube: <channel>".
- Queue entry context menu: Starten, Pausieren, Fortsetzen, Überspringen,
  Zurücksetzen, Abbrechen, Details bearbeiten, Nach oben schieben, Nach
  unten schieben, Aus der Liste entfernen. Edited details are applied after
  the upload has finished.
- Add-videos dialog "Videos in die Warteschlange einreihen": file list with
  buttons +, up, down, -, x, T; tabs "Allgemeine Daten", "Benachrichtigungen",
  "Playlists"; character counters for title (100), description (5000) and
  tags (500); thumbnail, visibility, scheduled publish, category, language,
  license, embedding, public stats, notify subscribers, auto levels,
  stabilize; buttons "Hinzufügen" and "Abbrechen".
- Playlists dialog "Playlists verwalten": read-only list and "Playlists
  aktualisieren!"; the text says add/edit/remove are planned (not built).
- Links: source code repository and the download folder.

Differences to the source: none found that change behavior. The PDF says
the update check runs "on every application start", which matches
MainForm.cs (UpdateForm is shown after loading).

## 6. Command line, startup parameters, unattended modes

| Executable | Arguments | Evidence |
|---|---|---|
| STFU.AutoUploader.exe | One optional flag `showreleasenotes`, matched case-insensitively at any position; any other argument is ignored silently. It opens the release notes window after start-up, like the saved setting ShowReleaseNotes does. | AutoUploader/Program.cs:30, MainForm.cs (bgwCreateUploaderRunWorkerCompleted) |
| stfu-updater.exe | Two required positional arguments: (1) full path of the downloaded update zip, (2) full path of the app executable. No check: fewer arguments crash with IndexOutOfRangeException. It waits until no process runs from that executable path, extracts the zip, then starts the app with `showReleaseNotes`. | Executable.Updater/Program.cs:25, Executable.Updater/UpdateForm.cs, AutoUploader/Forms/UpdateForm.cs:98-104 |
| STFU.StandardUploader.exe | None. | StandardUploader/Program.cs |

So the LF statement "one startup argument" is correct for the main app; the
second argument use is the internal Updater hand-off.

Other start-up behavior (not arguments):
- All paths are relative to the current working directory: ./settings/,
  logs\, updaterlogs\, errors\, ReleaseNotes.rtf, stfu-updater.exe. Starting
  the exe from another directory uses other data. (Windows backslashes in
  some paths.)
- log4net is configured from log4net-stfu.config in the working directory
  (AssemblyInfo attribute).
- Every first-chance exception is logged as an error, except 308 "resume
  incomplete" responses, cancellations and exceptions from mscorlib
  (Program.cs:23 and LogException).
- ServicePointManager.DefaultConnectionLimit is raised to int.MaxValue.
- Start sequence (background worker): load all ./settings files, reload the
  playlists from YouTube when an account exists, assign templates without a
  playlist-service account to the first one, reattach jobs to the account,
  create uploader and AutoUploader. Then: delete a leftover
  stfu-updater.exe, show release notes if asked, run the update check (if
  the user installs an update the app closes), enable the UI.

Unattended modes: none. There is no headless mode, no auto-start of the
AutoUploader or the queue at launch, and no argument to start uploading.
The user must press "Start!" / "Sofort starten!" or use "Zeiten festlegen
und Autouploader starten". Start requires a connected account and at least
one active path (MainForm.ConditionsForStartAreFullfilled). The only
"unattended" parts are the end actions (close app or shut down after the
queue is done) and waiting for watched programs.

## 7. TODO/FIXME comments and known problems

TODO and workaround comments (all comments searched for TODO, FIXME, HACK,
XXX, workaround and similar German words):

| Location | Comment (translated) | Meaning for the port |
|---|---|---|
| Lib.Youtube/Upload/JobUploader.cs:36 | "How do I do this with the tags..?" | Tags are not in the watched property list, so changing only the tags of a job after its upload does not re-run the change-details step. A4 must confirm; the new app should treat tags like the other fields (flag as deliberate difference). |
| Lib.Youtube/Upload/Steps/VideoUploadStep.cs:168, :175 | "Workaround: restart the upload" when the session is gone (404) or any other status error | Resume falls back to a full restart (A4; spec improves this). |
| Lib.Youtube/LanguageCategoryLoader.cs:45 | "Save to disk and load earlier than when the template opens." | Outdated: languages.json is persisted by LanguagePersistor. Load-on-demand remains (A3). |
| Lib.Youtube.Automation/Internal/Templates/TemplateVideoCreator.cs:54 | "Video must get the mail-sending information, best via its own class!" | Notification settings are copied from the template into each job (YoutubeJob.NotificationSettings). A7. |
| Lib.Youtube/Upload/YoutubeJob.cs:83 | "This actually belongs to the job" (on NotificationSettings) | Same topic; the new model keeps notification settings per job. |
| Lib.Youtube.Interfaces/Model/IYoutubeJob.cs:15-16 | "Step stuff probably must move away from UploadStatus, the JobUploader is the step manager (?). How do I then tell the GUI the current step?" | Design debt; the new pipeline keeps step state in the pipeline and publishes it as events (A4). |
| Lib.Updater/VersionChecker.cs:50 | "currentVersion is greater (???) than the newest version" | Version compare edge case (A7). |

Known problems found in the code (not marked by comments):

| # | Problem | Evidence | Step |
|---|---|---|---|
| P1 | JSON files are overwritten in place, save errors are only logged: data loss (already LF 8). | *Persistor.cs | A8 |
| P2 | Data and log paths are relative to the working directory and partly use Windows separators. | MainForm.cs:610 ff., log4net-stfu.config | A8, A9 |
| P3 | Empty catch blocks hide errors: taskbar update (MainForm.cs:456-457), queue control removal (JobQueue.cs:163-164), stfu-updater.exe deletion (MainForm.cs:750-753), Drive version query (VersionChecker.cs:84-85), process inspection in the Updater (Executable.Updater/UpdateForm.cs:68). | as listed | all |
| P4 | Update check without network: the failed Drive query is swallowed, then `file.Name` is logged on a null file, which throws (VersionChecker.cs:90). How the caller handles it needs checking. | VersionChecker.cs:84-90 | A7 |
| P5 | stfu-updater.exe crashes when started with fewer than two arguments; it busy-waits (Thread.Sleep 100) for the app to exit. | Executable.Updater/Program.cs:25, UpdateForm.cs | A7 |
| P6 | Script errors are swallowed and give empty text (already LF 6; DEC QL14 keeps the empty result but adds a log explanation). | ExpressionEvaluator.cs | A6 |
| P7 | Extra assembly lookup uses the Windows GAC via fusion.dll. | AssemblyNameResolver.cs:58 | A6 |
| P8 | Windows-only OS calls: shutdown.exe -s -t 60, explorer.exe for the log folder, TaskbarManager, NotifyIcon. | MainForm.cs:991, :1014, :418-455 | A5, A9 |
| P9 | The end action and the speed limit are not saved; they reset on every start. | MainForm.cs:737, :739 | A2, A8 |
| P10 | Secrets: hard-coded client data (redacted), tokens and the playlist-service password logged at debug level (LF 2), and the OAuth client secret sent as the "key" URL parameter of the Gmail call. | YoutubeClientData.cs:5-15, MailSender.cs:31 | A3, A7 |
| P11 | All first-chance exceptions are logged as errors, also handled ones, which floods the log. | AutoUploader/Program.cs:23 | A9 |
| P12 | Single account is assumed with Single()/First() in many places (for example revoke, channel link, job account fallback). | MainForm.cs:587, :804 | A3 |
| P13 | The hidden Twitter "disconnect" menu posts a test tweet (dropped feature). | MainForm.cs:1294 | - |
| P14 | The StandardUploader and Lib.Interfaces are dead code (not in the solution, StandardUploader does not compile). | STFU.sln | A2, Q1 |
