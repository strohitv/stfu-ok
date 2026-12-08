# Spec changes (legacy source vs. docs/spec)
Each entry: where the legacy source contradicts or goes beyond docs/spec,
the source location, and a proposal. The owner decides; answers go to
docs/DECISIONS.md.

- [x] SC1 (A1) spec/02-context.md says the old app talked to Google "without
  any Google library". True for YouTube and Gmail (hand-written HTTP in
  STFU.Lib.Youtube.Services and STFU.Lib.MailSender/MailSender.cs:31), but
  the Updater uses Google.Apis.Drive.v3 1.54.0 to find and download updates
  (STFU.Lib.Updater/VersionChecker.cs:72). Decision: no behavior change; the
  spec sentence is only imprecise. Where releases come from in the new app
  stays open for A9 (DEC QL8).

- [x] SC2 (A4) ADD 5 "Thumbnails: load, validate and resize like the old
  ThumbnailLoader". The old app does not resize or validate thumbnails before
  upload: ThumbnailUploadStep sends the file unchanged
  (STFU.Lib.Youtube/Upload/Steps/ThumbnailUploadStep.cs:65-78). ThumbnailLoader
  (STFU.Lib.Common/ThumbnailLoader.cs) only scales images for the queue view
  and for 192x108 images in mails. Decision: upload the file unchanged as
  before, add a validation (format, size limit) with a clear message, and use
  load/scale only for display and mail. Resizing before upload would be a new
  feature.
- [x] SC3 (A4) ADD 5 "the counter resets when progress is made" (as in the old
  app). In the old code the reset never fires for video and thumbnail uploads,
  because progress reads 0 after each failed attempt
  (Steps/RetryingUploadStep.cs:65-70, ThrottledUploadStep.cs:54-59,
  UploadStatus.Progress getter). Decision: implement the intended rule, reset
  the counter when the confirmed byte count grew since the last attempt, and
  flag it as a deliberate difference.
- [x] SC4 (A4) ADD 5 lists the steps as video, thumbnail, playlist, playlist
  service, details. The old order is video, thumbnail, details, playlist,
  playlist service (STFU.Lib.Youtube/Upload/JobUploader.cs:60-64), and the
  details step always runs once after the upload. Decision: keep the old
  order; whether the unconditional details update stays (it costs quota) is
  an A9 question.
- [x] SC5 (A4) ADD 5 "Editing a job's details after the upload re-runs the
  affected steps (verify)". Verified, with three legacy effects the ADD does
  not mention (docs/analysis/04-upload-pipeline-old.md 1.7): tags changes are
  not re-sent; after a successful job the completion actions (move, cleanup
  script) fire again; editing a job that has not started runs the single step
  without uploading the video. Decision: re-send tags too, run completion
  actions once per job, and store edits of unstarted jobs without running
  steps.

- [x] SC6 (A5) Template selection, ADD 4 / DEC QL13 "closest matching
  directory by the old distance rule, empty default template when none
  matches". Two legacy effects (docs/analysis/05-autouploader-old.md 2.1, 2.2):
  (1) for a recursive path the distance walk stops at the drive root and still
  returns a number, so a recursive path matches files outside it
  (STFU.Lib.Youtube.Automation/Paths/Path.cs:79-98); (2) the empty default
  template has an empty title, so such an upload fails at YouTube after 10
  attempts (Internal/Templates/TemplateVideoCreator.cs:37-42). Decisions: (1)
  treat a file outside the path as "no match"; (2) use the file name
  without extension as title when the evaluated title is empty
- [x] SC7 (A5) Ignore rules and archive, ADD 3. (1) "ignore path" is not a
  stored per-directory flag but the per-run option "Pfad dieses mal nicht
  überwachen" of the start-times dialog (ObservationConfiguration.IgnorePath).
  (2) The "list of videos that must not be uploaded" is the archive itself.
  (3) The archive holds only successful jobs (moved at app close) and manual
  entries, not removed or failed jobs (AU MainForm.cs:552-562). (4) The
  underscore rule misses files in subdirectories for watcher events
  (AutomationUploader.cs:351 checks the relative name). Decision: keep (1)
  to (3) as in the old app, and archive successful jobs right when they
  finish instead of at close; fix (4) by checking the file name only.
- [x] SC8 (A5) Start-times dialog (DEC QL3 scheduling in v1). Two legacy
  effects: the global "Für alle nicht eingestellen Pfade" values are almost
  never applied because each path's start date is prefilled
  (AU Forms/ChooseStartTimesForm.cs:61-78), and "Eigener Starttag" never takes
  effect because HasCustomStartDayIndex is never set
  (AU Controls/ChooseSingleStartTimeControl.cs:130-146,
  AutomationUploader.cs:207). Decision: implement the evident intent (global
  values for paths the user did not change; the chosen start slot is used)
  and flag it as a deliberate difference.

- [x] SC9 (A6) ADD 1 "<fieldname>: replaced by the value of that field of the
  planned video or built-in field". In the old app simple placeholders only
  look up planned-video fields; the built-in constants (file, filename, ...)
  exist only inside <<< >>> code blocks, so `<file>` gives ""
  (STFU.Lib.Youtube.Automation/Programming/ExpressionEvaluator.cs:380-396).
  Also `fileext` includes the dot although the editor help says "mp4".
  Options: (a) keep the old behavior exactly; (b) also resolve the built-in
  constants as placeholders (planned-video fields win on a name clash). In
  both cases fileext keeps the dot and the help text is corrected. Decision: (a)
- [x] SC10 (A6) Standard function FindNumber
  (Programming/StandardFunctions.cs:48-88) depends on the OS culture's decimal
  separator and returns odd values: "Teil 3, Folge 4" gives "3,", "Folge, 4"
  gives ",". Existing user templates may rely on it. Options: (a) port it
  exactly, with the separator from the app's locale setting instead of the OS;
  (b) port it exactly with a fixed "," (German); (c) fix it (a separator only
  between digits) and flag the difference. Decision: (c)
- [x] SC11 (A6) ADD 2 "keep correct behavior" for the next upload suggestion.
  The old app advances and saves it when a video is QUEUED, not uploaded, and
  never rolls it back (Internal/Templates/TemplateVideoCreator.cs:96-101,
  AutoUploader MainForm.AutoUploader_FileToUploadOccured); the W3 "T" button
  even advances it when the dialog is canceled. Options: (a) keep "advance
  when queued" but not in a canceled dialog; (b) advance only after a
  successful upload (then two videos queued together need the calculator's
  in-run state to get different dates). Decision: (a)
- [x] SC12 (A6) Scheduling defects found by simulation
  (docs/analysis/06-templates-scripts-old.md 2.4): an endless loop with two
  publish times on the same weekday and a past start date, and the same-day
  rule reading stale values. Proposal: implement the evident intent (next
  entry in list order at its next occurrence after previous time + skip
  days; a past start moves forward), keep list order and skip-day semantics,
  and flag the loop fix as a deliberate difference. Decision: yes, implement evident intent pls
- [x] SC13 (A6) Script lifecycle. In the old app the cleanup script never
  runs for a job resumed after an app restart (state only in memory), and a
  compile error in the preparation script removes the standard functions and
  constants for that video. Proposal: keep the per-video state (preparation,
  fields, cleanup share variables), recreate it when a job resumes after a
  restart (preparation runs again), and keep functions and constants when the
  preparation script fails. Decision: yes, do that.

- [x] SC14 (A7) ADD 10 "Settings as in the old app (for example check at
  startup and an interval)". The old app has no Updater settings: it checks
  once at every start, always, and never periodically
  (STFU.Executable.AutoUploader/Forms/UpdateForm.cs, MainForm.cs). The only
  related setting is "show release notes at next start" (default on, so the
  notes appear at every start until unticked). Options: (a) port exactly:
  check at every start, no settings; (b) add a setting to turn the check at
  start off (a new setting); (c) (b) plus a periodic check while running.
  Release-notes setting: keep, but default it to "show once after an update"?
  (yes/no). Decision: (a) and Release-notes setting stays exactly as is.
- [x] SC15 (A7) ADD 7 "Four events as in the old app". Legacy effects
  (docs/analysis/07-notifications-updater-playlistservice-old.md 1.2, 1.4):
  the "found" mail goes out for every queued job (also manual adds), the
  "found" desktop note only for AutoUploader finds; the "started" mail is
  sent again on every restart of a job; a "finished" mail is sent again after
  post-upload edits; the mail shows the English privacy name; description and
  tags are not HTML-escaped; the failed mail points to a no longer existing
  "errors" folder and gives no reason. Proposal: same event rules for desktop
  and mail ("found" = queued by the AutoUploader or by hand, "started" once
  per job, "finished" once per job, consistent with SC5), German privacy
  text, escape all values, replace the "errors" hint with the error reason
  and the log folder. Owner decides whether the "found" rule should be
  AutoUploader-only instead. Desicion: proposal accepted.

- [x] SC16 (A9) Unconditional details update after every upload. The old
  pipeline always runs a videos.update with the same snippet and status right
  after the thumbnail step (STFU.Lib.Youtube/Upload/JobUploader.cs:60-64),
  which costs quota on every upload; no comment explains why (A3 3.4, A4
  1.2). SC4 kept the order and left this open. Options: (a) keep it (safe,
  costs quota); (b) run the details step only when the job was edited after
  the insert or when a field is known to be ignored by insert (to be
  verified in the YouTube adapter tests); (c) drop it. Decision: The reason was because insert didn't always fill all fields. If you can ensure it's running correctly, then (b). Otherwise (a)
- [x] SC17 (A9) "Local data wins" on edits after the upload. The old app
  overwrites snippet and status completely from local data without reading
  the video first, so changes made in YouTube Studio meanwhile are lost
  (A3 3.4). The design PDF claims the app reads videos before editing; the
  code does not. Options: (a) keep "local data wins"; (b) read the video and
  send only the fields the user changed in the app. Decision: (b)
- [x] SC18 (A9) End-action conditions. The old app waits for the chosen
  programs only when the AutoUploader runs, not for a queue-only run, and
  runs the end action also after failed uploads
  (docs/analysis/05-autouploader-old.md 3.1). Proposal: one rule for both
  kinds of run: the end action runs when no job is waiting or running and
  all chosen programs have ended; failed jobs do not prevent it (as before). Decision: proposal accepted.
- [x] SC19 (A9) Duplicate path comparison per OS (ADD 3 "case rules from the
  old app, verify per OS"). The old app lowercases paths on every OS
  (Automation/AutomationUploader.cs:351-353). Options: (a) case-insensitive
  everywhere (old behavior; on Linux two files that differ only in case
  count as one); (b) case-insensitive on Windows and macOS, case-sensitive
  on Linux (proposal). Decision: (b)

### Differences already decided by docs/spec or docs/DECISIONS.md (no action)

Listed so the file covers every difference found in A1-A9. The new app
follows the spec; each is flagged as a deliberate difference in tests.

| Topic | Old app (analysis) | New app (source of the rule) |
|---|---|---|
| Google access | hand-written HTTP (03 1.1) | official client libraries (spec/05) |
| Proxy | system proxy ignored (03 1.1) | OS/JVM proxy respected (spec/05) |
| Error detection | only quota errors detected; other failures count as success (03 1.4) | all errors mapped to own error types, backoff for transient ones (spec/05) |
| Authorization | fixed port 10801, no state/PKCE, OOB variant, no revoked handling, token used 1 min after expiry (03 2) | library loopback flow, "authorization required" state with re-sign-in (spec/05, spec/06); OOB is retired by Google |
| Tokens | plain JSON, copied into queue/archive files (03 2.2, 04 2.1) | credential store per account, never in the database (spec/06, spec/11) |
| Secrets in logs | tokens, client secret, passwords, session URI logged at INFO (03 1.4, 04 R7, 07 3.2) | never logged (spec, LF 2) |
| Client secret in URLs and to the playlist service | yes (03 2.5, 07 3.2) | never (ADD 6, spec/05) |
| Upload transfer | one request for the rest of the file, infinite timeout (04 R8) | chunked resumable upload, explicit timeouts (spec/05) |
| Resume persistence | queue saved only on normal close (04 2.1) | resume state saved per chunk in a transaction (spec/05, spec/11) |
| Resume safety | no file check, no "finished but result lost" handling, duplicate upload after close between steps (04 R2-R4) | fingerprint check, finished-upload detection, step state persisted (spec/05; 08 schema) |
| Stuck jobs after restart | Paused/Broke/QuotaReached block the slot (04 R5, R6) | clear resumable states and a persisted quota wait (spec/05) |
| Quota reset | 09:00 local + 1-59 min, wrong outside Germany (04 3.2) | next midnight America/Los_Angeles + random delay, injected clock (ADD 5) |
| File readiness | queued on first event, busy wait for write access at upload start (05 1.2) | writable check plus stability period, temp-file ignore list, debouncing (spec/07) |
| Monitoring robustness | no overflow handling, no rescan, missing directories skipped for the run (05 1.1-1.2) | native/polling per directory, overflow handling, safety rescan, return to native (spec/07) |
| Script errors | runtime errors not caught, no timeout (06 3.2) | empty result plus log entry, never crash, timeout (DEC QL14, spec/07) |
| Script language | C# (Roslyn), extra assemblies | Kotlin script definition, extra JARs (DEC QL1, QL2) |
| Data storage | JSON files next to the exe, in-place writes (08 1.1) | SQLite/PostgreSQL in the app data directory with migrations and backups (spec/11) |
| Accounts | single account assumed with Single()/First() (A1 P12) | multi-account-ready core with a single-account policy (spec/06) |
| Taskbar | Windows only, Normal state only, never cleared (05 4) | Windows/macOS/Linux, states normal/paused/error/none, clearing, throttling (spec/08) |
| End actions, notifications | Windows only (05 3.1, 07 1.3) | Windows, macOS, Linux with no-op fallbacks (DEC QL7, QL9) |
| Texts | hard-coded German (08 2) | resource bundles with keys (spec/12) |
| Twitter | hidden feature that posts a test tweet (A1) | dropped (DEC QL6) |
| StandardUploader | non-working stub (02 2) | not ported (DEC Q1) |
| Playlist service | full client and UI (07 3) | design only, port and disabled step (DEC QL5, ADD 6) |
