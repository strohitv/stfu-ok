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
