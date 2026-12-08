# 07 Notifications, Updater, playlist service (step A7)

Source: legacy-csharp/ (read-only). Paths relative to it; AU =
STFU.Executable.AutoUploader. The old app was not run; "(reading)" marks
conclusions from code paths only. Secrets: file:line only.

## 1. Notifications

### 1.1 Settings

- Per template (W6 tab "Benachrichtigungen"): MailTo (receiver address,
  free text, not validated) and eight flags: video found, upload started,
  upload finished, upload failed, each for desktop and mail. Defaults:
  desktop "finished" and "failed" on, everything else off
  (STFU.Lib.Youtube.Automation/Templates/Template.cs).
- When a video is created, the template's values are copied into the job's
  NotificationSettings (TemplateVideoCreator.cs:54-66). After that they
  belong to the job and can be edited per video in C3 (tab
  "Benachrichtigungen"); later template changes do not affect queued jobs.
- The mail group in W6 and C3 is disabled, with the hint "Wenn du mit dem
  Uploader Mails verschicken möchtest, musst du den Account mit aktiviertem
  Haken für den Mailversand neu verknüpfen!", when the account was linked
  without the Gmail permission.

### 1.2 Events and triggers

| Event | Desktop (AU MainForm, tray balloon) | Mail (STFU.Lib.Youtube/YoutubeUploader.cs) |
|---|---|---|
| video found | AutoUploader only: AutoUploader_FileToUploadOccured (MainForm.cs:201-216); not for videos added by hand | every time a job is queued: RegisterJob (:202-209), so also for the add-videos dialog and for "In Warteschlange verschieben" from the archive |
| upload started | UploaderNewUploadStarted (:104-121), every time the runner starts the job | right after `nextJob.Run()` in StartJobs (:373-380), every start, so again after an app restart or "Starten" |
| upload finished | job state becomes Successful (Job_PropertyChanged :123-172) | job state becomes Successful (:436-443) |
| upload failed | job state becomes Error | job state becomes Error (:444-451) |

Notes (reading):
- Desktop "finished/failed" listens only from the moment the runner starts
  the job until it reaches a final state; mail listens for the whole time
  the job is in the queue. So after an edit re-runs steps of a finished job
  (A4 1.7), a second "finished" MAIL goes out, but no desktop balloon.
- Canceled jobs send nothing. Broke (temporary failure) and QuotaReached
  send nothing; only the final Error after 10 attempts does.
- Mails are sent synchronously on the calling thread (watcher, runner or UI
  thread), so a slow Gmail call delays queueing or starting.

### 1.3 Desktop notification

- WinForms NotifyIcon in the tray, always visible, tooltip "Strohis Toolset
  Für Uploads", app icon. No menu, no click action.
- ShowBalloonTip with 10,000 ms timeout and icon Info for every event (also
  for failures). Texts:

| Event | Title | Text |
|---|---|---|
| found | Neues Video in der Warteschlange | Das Video '{title}' wurde in die Warteschlange aufgenommen. |
| started | Upload wurde gestartet | Das Video '{title}' wird nun hochgeladen. |
| finished | Upload abgeschlossen! | Das Video '{title}' wurde erfolgreich hochgeladen. |
| failed | Upload fehlgeschlagen. | Das Video '{title}' konnte aufgrund eines Fehlers nicht hochgeladen werden. |

### 1.4 Mail

Transport (03 section 1.2 G1 and 2.4): Gmail API users/me/messages/send
with the account's token that has the `gmail.send` permission; From is
filled by Gmail (the channel owner's Google address); To = the job's
MailReceiver. Nothing is sent when there is no token with mail permission
or the receiver is empty (silently, STFU.Lib.MailSender/MailSender.cs:25).
Failures are logged and ignored; success is logged as an ERROR entry
(:69).

Subjects (YoutubeUploader.cs):

| Event | Subject |
|---|---|
| found | `Wartet: '{title}' ist in der Warteschlange!` |
| started | `Start: '{title}' wird jetzt hochgeladen!` |
| finished | `Erfolg: '{title}' wurde erfolgreich hochgeladen!` |
| failed | `Fehler: '{title}' konnte nicht hochgeladen werden` |

Body (STFU.Lib.MailSender/Generator/*MailGenerator.cs): HTML, built by
string.Format from one template per event. Common layout: a colored header
box (found #FFC, started #CFF, finished #CFC, failed #FCC) with the
thumbnail (192x108 PNG as a data URI, the "Kein Thumbnail" image when
missing) and the title; then "Hallo {account title}," and an event text;
then, except for "failed", a table with Titel, Sichtbarkeit,
Veröffentlichung am, Beschreibung, Tags; then "Vielen Dank, dass du mein
Tool benutzt!" and "strohi".

| Event | Event text (HTML entities decoded) |
|---|---|
| found | Dein Video **{title}** wurde in die Warteschlange aufgenommen und ist damit zum Upload bereit. / Sobald der Upload beginnt, wird es mit folgenden Einstellungen auf Youtube hochgeladen: |
| started | Dein Video **{title}** wird nun mit folgenden Einstellungen auf Youtube hochgeladen: |
| finished | Dein Video **{title}** wurde erfolgreich auf Youtube hochgeladen! / Es steht dort nun mit folgenden Einstellungen zur Verfügung: |
| failed | Dein Video **{title}** konnte leider nicht erfolgreich hochgeladen werden... / Der Upload wurde mit einem Fehler abgebrochen. Genauere Infos findest du im Unterordner "errors" in den Logdateien. Solltest du Hilfe benötigen, kannst du dich gerne an mich wenden. |

Table values: title and account title HTML-encoded; Sichtbarkeit = the
ENGLISH enum name ("Public", "Unlisted", "Private"; a German text is
computed but not used, a bug); Veröffentlichung am = publishAt as
`dd.MM.yyyy HH:mm` or "keine Veröffentlichung geplant"; Beschreibung = the
first 497 characters plus "..." when longer than 500, NOT HTML-encoded and
without line breaks converted; Tags joined with "," and NOT encoded. The
finished mail contains no link to the video. The failed mail points to an
"errors" folder that the current app no longer writes (A1). The failed
mail gives no reason.

Problems (reading): unencoded description and tags allow HTML injection
into the user's own mail; the wrong privacy text; the outdated hint; the
success log level. Proposals in SC15.

### 1.5 Mapping to the new app (ADD 7)

Core notification service decides per event and per job settings; ports:
desktop notification (cross-platform, no-op fallback) and mail (Gmail
adapter); German texts from bundles (A8 assigns keys); failures are logged
and never affect uploads. The Gmail permission rules are in 03 section 2.4.

## 2. Updater (Automatic Update)

### 2.1 Parts

| Part | Role |
|---|---|
| STFU.Lib.Updater (Updater, VersionChecker, Downloader, UpdateInformation, IUpdater) | check, download, extract the helper |
| AU Forms/UpdateForm (W13, "Suche nach Updates...") | runs the check at start, asks, downloads, starts the helper, closes the app |
| STFU.Executable.Updater (`stfu-updater.exe`, v1.2.0: Program, UpdateForm "Installiere neue Version...", Updater) | helper process that replaces the installation and restarts the app |
| AU Forms/ReleaseNotesForm (W12) + ReleaseNotes.rtf + AutoUploaderSettings.ShowReleaseNotes | release notes after the update |

### 2.2 Release source and version check

- Google Drive v3 through the .NET client library, anonymous with an API key
  (STFU.Lib.Updater/VersionChecker.cs:72-75, Downloader.cs:19-22; key in
  YoutubeClientData, redacted).
- files.list with `q = '<folder id>' in parents` on the public download
  folder (the same folder as the README and design PDF links), then the
  FIRST file with MIME type `application/x-zip-compressed`. The API's
  default order is used, so the "latest" file is simply the first zip the
  API returns; the folder is expected to hold one zip (reading).
- Version = the second "-"-separated part of the file name, "v" removed
  (for example `<name>-v0.7.1-<rest>.zip` gives 0.7.1; the real file names
  are not in the source). Current version = the app's ProductVersion
  (AssemblyVersion 0.7.0).
- Compare part by part as integers, missing parts count as 0, over the
  number of parts of the NEW version; newer if the first differing part is
  bigger. A non-numeric part (for example "0.7.1beta") makes int.Parse
  throw.
- Errors: the files.list call is wrapped in an empty catch; with no result
  the following log line dereferences a null file and throws
  (VersionChecker.cs:90). Both kinds of exception end up in the
  BackgroundWorker of W13, whose completion handler ignores `e.Error`, so
  the outcome is "no update" without a message. This answers A1 P4.

### 2.3 Flow

At every start, after loading and the release notes (A1 section 6):
1. W13 runs the check in the background ("Es wird nach Updates gesucht.
   Bitte warten...").
2. No update: the dialog closes, the app continues.
3. Update: message box "Update verfügbar!" / "Ein Update auf Version {v} ist
   nun verfügbar. Soll es heruntergeladen und installiert werden?"
   (Ja/Nein). "Nein": continue; it asks again at the next start.
4. "Ja": download the file through Drive media download to
   `stfu-update-{v}.zip` in the working directory ("Update wird
   heruntergeladen."). No checksum or signature; a failed download still
   returns the (partial) file (Downloader.cs).
5. Extract only `stfu-updater*.exe` and `log4net-updater*.config` from the
   zip into the app directory ("Updater wird extrahiert. Programm startet
   anschließend neu."), retrying each entry up to 12 times every 5 s
   (STFU.Lib.Updater/Updater.cs:48-112, with a zip-slip path check).
6. Start `stfu-updater.exe "<zip path>" "<app exe path>"`, close W13 with
   Yes, and the main window closes (MainForm.bgwCreateUploaderRunWorkerCompleted).
   If no helper was extracted: "Fehler beim Download!" / "Es gab leider
   einen Fehler beim Herunterladen des Updates, daher kann es nicht
   installiert werden." and the app continues.
The check runs only at start, before any upload, so it never interrupts an
upload. There is no setting to turn it off and no periodic check.

### 2.4 Helper executable (STFU.Executable.Updater)

1. Wait until no running process has the app exe path as its main module
   (busy wait, 100 ms).
2. Backup into `stfu.old` in the app directory: delete an old `stfu.old`;
   COPY every subdirectory except `stfu.old` and `updaterlogs` into it and
   then DELETE it, except `settings`, which is copied but kept; MOVE every
   top-level file except the helper itself and the zip into it. Copies retry
   12 times every 5 s. (So `logs` and `lib` are moved away; the old logs end
   up in the backup.)
3. Extract every zip entry except `stfu-updater*` into the app directory
   (zip-slip check, directories created).
4. Delete the zip. Success: start the app with `showReleaseNotes`, close.
5. Any exception: `Successfull = false`; the window stays open with the last
   status text; no rollback from `stfu.old`, no message. The user has to
   restore by hand (reading).
Status texts (German, shown in the helper window): "Lösche altes
Sicherungsverzeichnis.", "Erstelle neues Sicherungsverzeichnis.",
"Sicherungkopie der alten Anwendung wird in den Ordner 'stfu.old'
verschoben.", "Sichere Ordner {name}.", "Sichere Datei {name}.",
"Installiere neue Version.", "Installiere Datei {name} in den Ordner
{path}.", "Lösche Installationsdateien.", "Konnte Datei nicht
extrahieren... Versuche es gleich erneut...", each followed by "Bitte
Warten...". The helper logs to updaterlogs\updater.log.
6. At the next start the app deletes the leftover `stfu-updater.exe`
   (it could not be replaced while running).

The helper replaces files in place, so it needs write access to the
installation directory (fine for an unzipped folder, not for
"Program Files" or a signed macOS bundle). Settings stay in ./settings and
survive.

### 2.5 Release notes and settings

- ReleaseNotes.rtf (German, cumulative history, newest first, for example
  "Version 0.7.0 BETA (15.10.2022)") ships in the zip.
- W12 opens when the app was started with `showreleasenotes` (after an
  update) or when the setting ShowReleaseNotes is true (default true, saved
  in autouploader.json), and from Hilfe > "Neue Funktionen". Checkbox "Beim
  nächsten Start anzeigen" sets the setting. A missing RTF file closes the
  window at once. Links in the text open in the browser.
- So with the default the notes appear at EVERY start until the user
  unticks the box (reading).
- Settings for the Updater itself: none (ADD 10 mentions "check at startup
  and an interval" as examples; the old app has neither, see SC14).

### 2.6 Port to the new app (input for A9)

Old behavior to keep: check at start, ask before installing, never during
uploads, backup of the old version, settings kept, release notes after the
update. Gaps the spec requires to close (ADD 10): integrity check of the
download, a release source without committed keys (A9 open question), per-OS
installation that works with the packaged builds, failures never affect
uploads, rollback on a failed install (proposal).
