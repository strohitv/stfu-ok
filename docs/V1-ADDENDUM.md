# Version 1 addendum: features the original spec does not cover

Source of requirements: the owner's decisions (docs/DECISIONS.md) and the
behavior of the old app (docs/analysis/00-legacy-findings.md, refined by the
analysis steps A1-A9). The rule for every feature below: port the behavior of
the old app, verified against legacy-csharp/, make it work on Windows, macOS
and Linux, and flag every deliberate difference. Do not add features that the
old app did not have.

Rules for all sections:
- Hexagonal: the core defines ports with plain types. Adapters do the OS,
  network and UI work. Everything a user can do goes through inbound ports.
- Account-aware where data belongs to a YouTube account (see spec/06).
- All user-visible text uses message keys and ResourceBundles (German now).
- No secrets in logs, exports or ports. Never log tokens, passwords, client
  secrets or resume handles.
- TDD with fakes and contract tests. Ported behavior gets characterization
  tests derived from the old source.

## 1. Template language and scripts
- Template text fields (title, description, tags, thumbnail path and the other
  fields the old app evaluates) support two kinds of placeholders:
  - <fieldname>: replaced by the value of that field of the planned video or
    built-in field,
  - <<< ... >>>: a code block, evaluated, result converted to text. The code
    inside the blocks is Kotlin.
- Predefined constants: file, filename, fileext, filenameext, folder,
  foldername, template (exact names and meanings from the old app).
- Built-in functions at least as in the old app (ReadFile, FindNumber,
  RemoveLeadingZeros, and anything else found by the analysis), available to
  every block.
- Per template: a preparation script (runs before evaluation) and a cleanup
  script (runs after the upload completes).
- Extra JARs: the user can list extra JAR files per template or globally (as
  the old app allowed extra assemblies). Document the security implications.
  Check how they are loaded in the scripting runtime and in the packaged app.
- Planned videos: per template, named entries with values for custom fields,
  matched to files as in the old app.
- Errors: a compile error, runtime error or timeout gives an EMPTY result for
  that expression and writes a log entry that explains the problem (which
  template, field and script, and the reason). It never crashes or stops the
  AutoUploader. No "needs attention" state for this (decision QL14).
- Validation: the template editor can validate expressions (the old app has a
  validity check) and shows the problems.
- Script editor with syntax highlighting (decision QL16). Opus proposes
  options and checks maintenance, license, Scene Builder/FXML integration and
  jlink compatibility, and asks before adding a dependency.
- Script editor autocompletion (owner request 2026-12-18): a basic
  completion while editing the Kotlin scripts and code blocks, for example
  the built-in functions and variables, the template's fields and Kotlin
  keywords, filtered by what is typed. It does not have to be advanced; a
  full Kotlin language server is not required.
- Sandboxing: mark clearly what scripts can do, and describe the approach
  (see spec/04). Scripts never receive credentials.

## 2. Publish scheduling
- Per template: publish times (weekday, time, skip days), "should publish at",
  and the "next upload suggestion" as in the old app.
- Per directory configuration: private upload override, custom start date,
  custom start day index.
- A start-times dialog before starting the AutoUploader, as in the old app
  (analysis A5/A6 describes it).
- The calculation lives in the core as a deterministic component with an
  injected clock and an explicit time zone. Take the exact rules from the old
  PublishTimeCalculator. Test day boundaries, skip days and daylight saving.
- The old app only advances the suggestion when appropriate. Verify the
  behavior (for example not advancing before the upload happens) and keep
  correct behavior.

## 3. Archive, post-upload actions, ignore rules, duplicates
- Archive of registered jobs (finished or removed). Operations as in the old
  app: delete from archive, move back to the queue.
- Duplicate definition (decision QL12): same full path as a job in the queue or
  the archive (case rules from the old app, verify per OS). Size and
  modification time are not used for now.
- Ignore rules: files whose name starts with an underscore are ignored. The
  per-directory "ignore path" flag and the list of videos that must not be
  uploaded work as in the old app.
- Move after upload (decision QL4): optional per directory configuration, move
  to the configured directory, with a numbered name on collision (like
  " (2)"). A failing move is logged and does not fail the upload.
- After a completed upload: cleanup script, completed-action trigger, notify.

## 4. Template selection (decision QL13)
- One template per directory configuration. For a file, the closest matching
  configured directory (by the old distance rule) whose filter matches wins.
- No matching directory: an empty default template is used, exactly as in the
  old app.
- The account of the entry is the account that owns the selected template
  (spec/06).
- Per-directory settings as in the old app: filter patterns (semicolon
  separated), inactive, search hidden, search recursively, search order (all
  orderings of the old app), move after upload.

## 5. Upload pipeline, retry, quota, bandwidth
- A job runs a pipeline of steps with per-step retry and states (decision
  QL15): video upload, thumbnail, add to playlist, send to playlist service
  (disabled in version 1), change video details. Job states as in the old app
  (not started, running, successful, error, broke, quota reached) plus the
  resume-related states of spec/05.
- Retry as in the old app: up to 10 attempts with a 90 second wait, the counter
  resets when progress is made. Make both configurable constants.
- Quota reached: wait until the quota resets plus a random delay. Use an
  explicit time zone for the YouTube quota reset instead of a hard-coded local
  hour, and verify the reset rule in Google's documentation.
- Editing a job's details after the upload re-runs the affected steps (change
  details, thumbnail, playlist), as in the old app (verify).
- Thumbnails: load, validate and resize like the old ThumbnailLoader. Decide
  the image library in step E6 and justify it.
- Bandwidth limit (decision QL10): a setting for the maximum upload speed
  (KB/s), applied to uploads as in the old app. Verify whether the limit is
  global or per job and whether uploads run in parallel. The limit is passed
  through the upload port as a plain number.
- Editing categories and languages: the lists come from YouTube and are
  cached, as in the old app.

## 6. Playlists and the playlist service
- YouTube playlists (decision QL5): list the user's playlists, choose a
  playlist per template, add the video after the upload (pipeline step).
- Playlist service: keep the option open but do not implement it. Provide the
  outbound port, the disabled pipeline step and a settings placeholder
  without UI. Do not send the OAuth client secret or any credentials to it.
  Note in docs that this would need a redesign of the old authorization
  handover.

## 7. Notifications (decision QL7)
- Four events as in the old app: video found, upload started, upload
  finished, upload failed. Per template: desktop notification on or off, mail
  on or off, mail receiver.
- Core: a notification service that decides what to send, behind ports.
  Adapters: desktop notification (cross-platform, no-op fallback when
  unsupported) and mail.
- Mail goes through the Gmail API with the user's own Google account, the same
  way as the old app, with German mail texts from message bundles. This needs
  an additional Google OAuth permission. Check Google's current rules for
  that permission (verification requirements, token lifetime for apps in
  testing mode) and document the impact for the owner. Failures to notify are
  logged and never affect uploads.

## 8. Run control
- End actions (decision QL9): the old app offers actions at the end of the
  run, including shutting down the computer (Windows only there). Port the
  full set so it works on Windows, macOS and Linux through a port with one
  adapter per OS and a safe no-op fallback. Use a delay or a cancel option as
  the old app does. Verify how each OS allows a shutdown without elevated
  rights.
- Wait-for-programs: the AutoUploader can wait until chosen OS processes have
  ended before the end action runs. Implement a cross-platform process
  watcher behind a port.
- Run control belongs to inbound ports so a later CLI can use it.

## 9. Manual upload mode (StandardUploader, decision QL11)
- The old StandardUploader is an alternative to the AutoUploader: a simpler
  window for uploading videos by hand. All its base features are in version 1.
- Analysis A2 documents it. Step A9 proposes how it fits (a mode or window of
  the same application, or a second launcher). Ask before deciding.

## 10. Updater (Automatic Update, decision QL8)
- Naming: call it "Updater" or "Automatic Update" everywhere (code, texts,
  docs, commits). Never "auto-updater", to avoid confusion with the
  AutoUploader.
- The old app has a separate Updater executable and library that check for a
  newer version, download it and install it, plus a setting that shows
  release notes after an update. Port this behavior (analysis A7) so that it
  works on Windows, macOS and Linux with the packaged builds.
- Design with ports and plain types: a release source (latest version,
  release notes, download location) and an update installer. Version
  comparison and the decision logic live in the core and are tested with
  fakes.
- Release source: the old app used a shared Google Drive folder with an API
  key. The new source is an open question for step A9. Do not decide it, and
  never commit credentials or keys.
- Safety: verify the integrity of every download (checksum or signature, as
  decided in A9) before installing. Never install while an upload is running
  unless the user chooses to. Failures of the Updater never affect uploads.
- Installing: a running application cannot always replace itself (for example
  on Windows), so a helper process or an installer step may be needed per OS.
  Analyze this in A9 and verify it in the packaged builds.
- Release notes are shown after an update (message keys, German now).
- Settings as in the old app (for example check at startup and an interval).
- Packaging (spec/13) must stay compatible with the chosen update approach.

## 11. Running in the background, one instance (owner request 2026-12-18)
- Closing the main window does not end the app: uploads, the AutoUploader
  and notifications go on. "Datei" > "Beenden" ends it, as do the end action
  "Programm schließen" and the Updater hand-over.
- Only one instance runs per user. Starting the app again while it runs
  shows the window of the running app and the new start ends at once.

