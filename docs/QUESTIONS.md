# Open questions
Format: - [ ] Q<n> (step) question. Options: ...
The owner answers in docs/DECISIONS.md and ticks the question here.

- [x] QL1 Template syntax: keep <field> and <<< >>> with Kotlin blocks? Response: YES
- [x] QL2 Extra assemblies referenced by scripts: support extra JARs? Response: YES, all base features should be availalbe in v1
- [x] QL3 Publish scheduling (weekday/time slots, skip days, start dates)? Response: YES, all base features should be availalbe in v1
- [x] QL4 Move after upload and underscore-ignore convention?  Response: keep both
- [x] QL5 YouTube playlists and add-to-playlist? [yes]. External playlist service? Response: Keep the option but we won't do it for now
- [x] QL6 Twitter account link (no posting found)? Response: No Twitter anymore
- [x] QL7 Notifications: desktop? [yes]. Mail via Gmail API (extra Google permission)? Response: keep the same way as in v1
- [x] QL8 Auto-updater? Response: YES, all base features should be availalbe in v1. Don't call it that because of potential confusion with AutoUploader, the main upload feature of the app. Only "Updater" or "Automatic Update" is better.
- [x] QL9 End actions (shutdown) and wait-for-programs? Response: port so that it runs on all regular OSes (Windows, macOS, Linux).
- [x] QL10 Upload bandwidth limit? Response: YES, all base features should be availalbe in v1
- [x] QL11 StandardUploader as separate app?  Response: This was an alternative to the AutoUploader. YES, all base features should be availalbe in v1
- [x] QL12 Duplicate definition:  Response: Path + Archive for now
- [x] QL13 Template selection = closest matching directory, default template if none? Response: Same as C# app
- [x] QL14 Script errors: mark entry as needing attention instead of an empty result? Response: No, empty result + some kind of logging, explaining the issue
- [x] QL15 Upload as a pipeline of steps with per-step retry and states? Response: YES, all base features should be availalbe in v1
- [x] QL16 Script editor with syntax highlighting? Response: YES, all base features should be availalbe in v1
- [x] Q1 (A2) The legacy StandardUploader is an unfinished stub: it is not in
  STFU.sln, does not compile (uses a missing AddAccountForm), throws
  NotImplementedException and cannot add videos (docs/analysis/01-features.md
  section 1). Manual uploads already exist in the AutoUploader (green "+"
  button, AddVideosForm). What does "StandardUploader in version 1" (QL11)
  mean? Response: the manual add-videos queue of the main app is enough,
  no separate StandardUploader
## Open questions from A9 (docs/analysis/09-architecture.md)
StandardUploader packaging is settled by Q1 (no separate StandardUploader).

- [x] Q2 (A9) Account versus channel (spec/06 rule 9). The old app uses the
  YouTube channel id as the account id (channels.list mine=true, first
  channel). One Google sign-in can manage several channels (brand accounts);
  the API uploads to the channel the user picked during consent. Options:
  (a) an account in the app = one channel (store channel id; a second
  channel = a second sign-in); (b) an account = one Google identity with a
  channel chosen per template (needs channel selection, not in the old app).
  Proposal: (a). Decision: (b)
- [x] Q3 (A9, spec/12) Default UI language: (a) always German until the user
  picks another language; (b) follow the OS language when a bundle exists,
  else German. Decision: (a) for now, language support will be implemented later.
- [x] Q4 (A9, spec/09 rule 12, spec/10 rule 12) OAuth sign-in without a
  browser on the machine (SSH, remote control, CLI). Options: (a) sign-in
  only on the host with a browser (desktop), other modes report
  "authorization required"; (b) print the auth URL and let the user paste
  the redirect URL from another machine's browser (loopback still
  required by Google); (c) Google's device flow, only if its allowed scopes
  cover YouTube upload and gmail.send (to verify). Also: may the OAuth
  loopback receiver bring an embedded HTTP server dependency (the library's
  receiver may use Jetty), or should we use the JDK's built-in
  com.sun.net.httpserver? Decision: (b) and OAuth receiver might bring an embedded one.
- [x] Q5 (A9) License of the new project (the old repository was public; no
  LICENSE is planned until DECISIONS.md names one). Options: (a) none for
  now (all rights reserved); (b) an open-source license you name (for
  example MIT, Apache-2.0, GPL-3.0); note the license compatibility of the
  chosen libraries (RichTextFX BSD-2, Google libraries Apache-2.0, ...). Decision: (a) for now, we'll do that later.
- [x] Q6 (A9, spec/09 rule 10) Remote file browsing for a later web/remote
  client: (a) no browsing, paths typed by hand; (b) browsing limited to the
  configured watch directories and their subfolders; (c) browsing limited to
  a list of allowed roots set on the host. Decision: probably (c) but sounds like something that's not relevant for the v1 version where a web / remote client won't exist.
- [x] Q7 (A9, spec/04, ADD 1) Script sandboxing on JDK 25 (no Security
  Manager): (a) trusted code in process with timeout and no credentials
  reachable (proposal for v1); (b) separate script-runner process killed on
  timeout; (c) restricted script definition (limits normal use). Decision: (a)
- [x] Q8 (A9, spec/10 rule 11 and 16) CLI later: should a CLI run work
  standalone (own process, instance guard refuses a second upload routine)
  or control an already running instance (needs a local control channel)?
  And how does the upload routine end in automated runs: when the queue is
  empty, only when stopped, or both (an option per run)? Decision: I don't understand the question. Probably standalone + instance guard. Upload routine ends when stopped.
- [x] Q9 (A9, spec/07) Native directory watching on macOS: the JDK's
  WatchService polls there. Options: (a) library io.methvin:directory-watcher
  (JNA + FSEvents, adds JNA); (b) own FSEvents binding with the FFM API (no
  new dependency, more work); (c) accept polling on macOS (spec says do not
  poll where a native mechanism exists, so this would be a spec change).
  Proposal: (a) if its maintenance looks fine in B-steps, else (b). Decision: proposal accepted.
- [x] Q10 (A9, ADD 10, QL8) Updater: release source ((a) GitHub Releases,
  (b) own HTTPS server with a JSON manifest, (c) the old Google Drive
  folder with an API key outside the repository); download verification
  ((a) SHA-256 over HTTPS only, (b) plus a detached signature with a key
  built into the app, for example minisign); install approach per OS
  ((a) portable app-image/zip with a helper that swaps folders and rolls
  back, (b) jpackage installers that the OS upgrades, (c) per OS: Windows
  installer, macOS app bundle, Linux "notify and link" only). The choice
  must fit the packaging (spec/13). Decision: release source: (a), download verification: (b), install approach per OS: (c)
- [x] Q11 (A9, spec/06 rule 4) Credential store: (a) a keyring library
  (for example java-keyring: Windows Credential Manager, macOS Keychain,
  Linux Secret Service; check maintenance) plus an encrypted-file fallback;
  (b) own FFM bindings for the three OS APIs plus the fallback; and for the
  fallback: key from a user-chosen master password, or a machine-bound key
  (weaker, no prompt)? Decision: Credential store: (a), fallback: machine-bound
- [x] Q12 (A9, ADD 1, ADD 5, ADD 7) New dependencies that need your OK:
  script editor ((a) RichTextFX CodeArea + own Kotlin highlighter, (b) the
  incubating JavaFX richtext CodeArea, (c) a WebView-based editor; proposal
  (a)); MIME mail building ((a) Jakarta Mail / Angus, (b) small own MIME
  writer); WebP thumbnails in the UI ((a) TwelveMonkeys ImageIO plugin,
  (b) no WebP preview). Decision: editor: (a), mail: (a), webp: (a)
- [x] Q13 (A9, spec/08) Linux taskbar progress (Unity LauncherAPI over the
  session D-Bus): (a) a D-Bus library (for example dbus-java), (b) FFM to
  libdbus/sd-bus, (c) call an external tool (gdbus), (d) no Linux taskbar
  progress (no-op). The launcher entry must match the .desktop file. Decision: (a)
- [x] Q14 (A9, ADD 8) "Wait for programs": select by process id as in the
  old app (a restarted program is not watched), or by executable name/path
  (also catches restarts; a change in behavior)? Decision: process id for now
- [x] Q15 (A9, spec/11) Importing old templates: the C# scripts and
  <<< >>> blocks will not run as Kotlin. Options: (a) import the text
  unchanged, mark the template "needs conversion" and keep it out of
  AutoUploader use until the user saves it; (b) import and comment out the
  code blocks; (c) do not import scripts. Decision: (a)
- [x] Q16 (A9, spec/07) Safety rescan misses: when rescans repeatedly find
  files that no event reported, should the directory switch to polling?
  Options: (a) never, only warn and count; (b) after N misses in a time
  window (N and window as settings or constants); (c) ask the user in the
  UI. Decision: (b), make N and time window application properties for now I guess
- [x] Q17 (A9, spec/09 rule 11) Remote control between uploaders (later):
  what may one uploader do on another (view the queue, add jobs, start/stop
  the routine, transfer video files)? How do uploaders find and pair with
  each other (manual address, mDNS, pairing code)? Where do the video files
  live (only on the controlled machine, or transferred)? Decision: can do everything, basically full admin. pairing: via code I guess. Video files should be transferred.
- [x] Q18 (A9, spec/10 rule 13) Terminal libraries for the later CLI
  (argument parsing, line editing/menus or full-screen UI): to be chosen
  when the CLI is planned; criteria: works in the jlink runtime, on Windows,
  Linux and macOS terminals, maintained. OK to postpone until then? Decision: yes please.
- [x] Q19 (A9, 08 2.3) Help menu and release notes: which help links stay
  (forum threads, Discord, download page, tutorial playlist, privacy policy;
  the Twitter link goes)? Release notes format: (a) Markdown or HTML per
  language shipped with each release, (b) keep RTF (needs an RTF renderer in
  JavaFX). Decision: no links stay for now, notes format will be HTML (a)
- [x] Q20 (A9, 03 2.4) OAuth scopes: keep the old broad `youtube` scope
  (plus optional `gmail.send`), or request a narrower set (for example
  `youtube.upload` plus what thumbnails, playlists and video updates need)?
  Both are "sensitive" scopes for Google's app verification. Decision: narrower set if possible.

## Open questions from B5
- [x] Q21 (B5, spec/09 rule 14) The test-only headless inbound adapter must
  "drive use cases and follow events", but the event port only comes with
  C2 (several subscribers, ordered per entity, snapshot query, throttled
  progress), and B5 does not depend on C2. Options: (a) split: B5 builds the
  headless test client now, driving the existing use cases through the
  inbound ports; following events is added to the client in C2, together
  with the event port (new C2 item); (b) B5 adds a minimal event port now
  (subscribe, one event for an added watch directory) that C2 extends;
  (c) move the whole test adapter item from B5 to after C2.
  Recommendation: (a), so that C2 designs the event port test-first without
  a premature shape from B5. Decision: (a)

## Open questions from C3
- [x] Q23 (C3, analysis/05) The old app can add files to the archive by hand
  ("Video hinzufügen", "Alle Videos als hochgeladen markieren"). It is not
  in C3. Which step should get it (C3b, C5 or a UI step)? Not blocking. Decision: C3b

## Open questions from C4
- [x] Q25 (C4, plan) The item "template model with all fields found in A6"
  needs docs/analysis/06, but C4's Read list has only ADD section 4,
  analysis/05 and DEC. analysis/05 2.2 lists only the defaults of the empty
  template (title, description, tags, thumbnail, category, privacy, license,
  embeddable, public stats, notify subscribers, auto levels, stabilize,
  scheduling, playlist, notifications, mail). Options: (a) add analysis/06
  (template model section) to C4's Read list; (b) C4 builds the model from
  the analysis/05 2.2 list, and C10/C11 (which read analysis/06) add the
  rest; (c) move the model item out of C4 into a step that reads
  analysis/06. Recommendation: (a), so the model is complete once. Decision: (a)
- [x] Q26 (C4, analysis/05 2.1, 1.5) Case rules for paths. The old app
  compares directory and file paths case-insensitively on every OS (also
  in the selection distance walk), and A9 proposed for duplicates:
  case-insensitive on Windows and macOS, case-sensitive on Linux. No
  decision exists. Options: (a) like the old app, case-insensitive on every
  OS; (b) per OS as proposed in A9, with the rule injected into the core by
  the adapter; (c) per file system, detected by the adapter. The same rule
  would then apply to duplicates in C5. Recommendation: (b). Decision: (b)
- [x] Q27 (C4, analysis/05 1.3) Filter patterns ("*.mp4;*.mkv") were
  matched by .NET rules, including the quirk that a 3-letter extension
  pattern also matches longer extensions ("*.mp4" matches "x.mp4x"). The
  selection rule needs the filter to match. Options: (a) port the quirk;
  (b) match the pattern exactly (only "*" and "?" wildcards), with the case
  rule of Q26. Recommendation: (b), flagged as a deliberate difference. Decision: (b)

## Open questions from C6b
- [x] Q32 (C6b, spec/07 Diagnostics, DEC Q16) Files found by a rescan that
  an overflow signal triggered are counted as misses now (the spec says
  "a rescan"). So one overflow that lost 3 files switches the directory to
  polling. Options: (a) keep it: every rescan counts; (b) overflow rescans
  log and count for diagnostics but do not count toward the switch to
  polling; (c) overflow rescans neither count nor warn (the loss was
  reported). Recommendation: (b). Not blocking; C6b behaves as (a) until
  decided. Decision: (b)

## Open questions from C9
- [x] Q35 (C9, ADD 5, analysis/04 1.6) Unit of the limit. ADD 5 says the
  setting is "KB/s"; the old app multiplies the UI value by powers of 1000
  and passes bytes per second; analysis/04 left the port unit to A9, and
  no decision exists. Options: (a) setting and port in bytes per second, the
  UI converts (kB/s, MB/s, decimal like the old app); (b) setting in
  kilobytes per second (1 kB = 1000 B), port in bytes per second; (c) both
  in KB/s. Recommendation: (a): one unambiguous number everywhere. Decision: (a)
- [x] Q36 (C9, analysis/04 1.6) On/off and default. The old app has a
  checkbox (off by default) plus a limit (default 1,000,000 B/s), and does
  not save either (resets at start). Options: (a) like the old app, not
  saved; (b) saved like the other settings: off by default, limit
  1,000,000 B/s when switched on; (c) saved, with "no limit" as a null
  value instead of a separate switch. Minimum when on? Recommendation:
  (c), minimum 1000 B/s (the old minimum read size). Decision: (a)
- [x] Q37 (C9, analysis/04 1.4, 1.6) Scope. The old limit applies per
  upload stream, video and thumbnail, which with one slot acts globally.
  Options: (a) one global limit, given to each video and thumbnail step
  through StepRequest; (b) also a per-job override (new, not in the old
  app). Recommendation: (a), since uploads run one at a time (DEC Q33h). Decision: (a)
- [x] Q38 (C9, analysis/04 1.6) Changing the limit during an upload. The
  old app applies a change at once to running streams (counters reset).
  Options: (a) same: the port gets a way to change the limit of a running
  step; (b) the new limit applies from the next step or retry.
  Recommendation: (a), as in the old app. Decision: (a)

## Open questions from C10
- [x] Q40 (C10, DEC Q24c, Q33c) Moving a video back from the archive
  (ArchiveService.moveBack) queues it directly, so it gets no details from
  its template (empty title and description) and no script session. The
  queue port and the AutoUploader go through VideoQueuing. Options: (a)
  move back through VideoQueuing with the entry's template (empty default
  template when it has none or it is gone); (b) leave it, the user edits
  the details. Recommendation: (a). Not blocking. Decision: if the video in the archive was already applied to a template, then no template again. Otherwise if added manually, apply template.

## Open questions from C12
- [x] Q43 (C12, analysis/05 2.5, ADD 3) Which directory's "move after
  upload" applies to a job. The old app decides when the job is created
  (nearest path with the option, also from the add-videos dialog). Today a
  queue entry stores only its template, not its directory. Options: (a) at
  queueing: store the move target on the entry (persisted with it later);
  (b) at completion: the closest directory of the entry's account with its
  current settings (changes made meanwhile apply). Recommendation: (a), as
  in the old app. Decision: (a)
- [x] Q44 (C12, analysis/05 3.4, DEC Q40, PROGRESS note) Moved-back
  entries. The old app attaches neither the cleanup script nor the move to
  an entry moved back from the archive. Today the cleanup would recreate
  the session from the kept template and run its preparation and cleanup
  scripts. Options: (a) an entry moved back with its template (Q40: empty
  details) runs no cleanup script and no move; a manual archive entry,
  which gets its template by path (Q40), is treated like a new entry
  (cleanup, and move per Q43); (b) every moved-back entry runs both.
  Recommendation: (a). Decision: (a)
- [x] Q45 (C12, ADD 3, PLAN C12 "completed-action trigger") What the
  trigger is. Proposal: after a successful upload the core runs, in this
  order and synchronously before the next job: cleanup script, move, then
  archive (the archive entry gets the new path, so a later scan does not
  queue the moved file again), then publishes one QUEUE_ENTRY_COMPLETED
  event per job with the final path. C13 (end actions) and C14
  (notifications) subscribe to it. Today archiving runs first and closes
  the script session, so this order is needed. Options: (a) as proposed;
  (b) a different hook (please describe). Decision: (a)
- [x] Q46 (C12, analysis/05 2.5) Move details. Proposal, as in the old
  app: skip when the source file is gone; create the target directory
  when missing; numbered name " (2)", " (3)", ... before the extension;
  the entry's path becomes the new location. Deliberate difference: a
  failure (move or cleanup script) is logged at WARNING with the paths
  (old: INFO), the job stays successful, and no notice is set on the
  entry. The file port gets "move" and "create directory" operations
  (fake now, real adapter in its E step; moving across drives is the
  adapter's job). Options: (a) as proposed; (b) changes (please describe). Decision: (a)

## Open questions from C14
- [x] Q49 (C14, ADD 7, analysis/07 1.1) Where a video's notification
  settings come from. ADD 7 says "per template". The old app copies the
  template's eight flags (found, started, finished, failed; desktop and
  mail) and the mail receiver into the job when it is queued; after that
  they belong to the job, can be edited per video (C3 tab
  "Benachrichtigungen"), and later template changes do not affect queued
  videos. Options: (a) as in the old app: copied to the queue entry when
  queued (stored with it, like the move target, DEC Q43); a video moved
  back from the archive with its template (Q44) gets the template's current
  settings, since the archive keeps none; per-video editing comes with the
  queue UI; (b) read from the template when each event happens (a template
  change applies to queued videos at once; no per-video settings).
  Recommendation: (a). Decision: (a)

## Open questions from C15
- [x] Q50 (C15, ADD 6, analysis/03 3.1) The list of the channel's
  playlists. Old app: all pages of the own playlists (id, title,
  publishedAt) are fetched at every app start when an account exists and
  on the button "Playlists aktualisieren!"; the whole cached list is
  replaced; not after sign-in; errors (also quota) are not caught.
  Proposal: an account-scoped cache (outbound repository, in memory now,
  database later) and an outbound "list playlists" port for the YouTube
  adapter (result: playlists, quota, authorization failed, failed); an
  inbound playlist port with "playlists of an account" (READ, in YouTube's
  order) and "refresh" (CHANGE_CONFIGURATION). A refresh replaces the
  cached list only on success; on failure the old list stays and the
  caller gets an error code. Options: (a) as proposed, refreshed at start
  for every account and on demand, as in the old app; (b) as (a), and
  also right after a sign-in (new); (c) on demand only (saves quota).
  Recommendation: (b). Decision: (b)
- [x] Q51 (C15, analysis/03 3.1) Changing the playlist of a queued video
  whose playlist step already ran (DEC Q33b re-runs the step). Old app:
  the video is added to the new playlist and stays in the old one; the
  same playlist twice gives a duplicate entry. Options: (a) as in the old
  app; (b) also remove it from the old playlist (the playlist item id must
  be stored on the entry, one more API call); (c) as (a), but never add it
  to a playlist it was already added to by this job. Recommendation: (a). Decision: (a)
- [x] Q52 (C15, ADD 6, analysis/07 3.5) Scope of the playlist-service
  placeholder. Proposal: core only, no adapter, no UI, no wiring: the
  outbound port as sketched in analysis/07 3.5 (availability, accounts,
  schedule/update/cancel an add, list tasks; no account linking, so no
  client secret ever leaves the app); a settings value (enabled = false,
  host, port, user) stored and edited later like the AutoUploader
  settings, the password going to the credential store when it exists;
  the template keeps its four service fields; the pipeline step stays
  always skipped ("not configured"), with a pin test. The README notes
  that the old authorization handover needs a redesign. Options: (a) as
  proposed; (b) also store the settings now and copy the template's
  service fields to the queue entry. Recommendation: (a). Decision: (a)

## Open questions from C16
- [x] Q53 (C16, spec/08) How the overall taskbar progress is computed.
  Old app (YoutubeUploader.cs:476-487, MainForm.cs:406-458): the average
  of the byte progress of the "started" jobs (running, paused, broke,
  quota reached), 0 without one; when the uploader is idle the bar is set
  to 100 % and stays; the state is always "normal"; it is never cleared.
  The new routine runs one job at a time, and only the video step has
  bytes (the other steps are tiny). Options: (a) batch bytes: from the
  moment the indicator appears until it is cleared, progress = (bytes of
  the jobs finished in this batch + confirmed bytes of the running job) /
  (bytes of the jobs finished in this batch + sizes of all open jobs),
  where open = in the queue, not skipped, not ERROR or CANCELED; a job
  whose video step is done counts as fully done; sizes come from the
  resume data or the file; so the bar never jumps back when a job is
  archived; (b) the running job only (0 to 1 per video, then starts
  again); (c) as in the old app, the average of the started jobs.
  Recommendation: (a). Decision: (a)
- [x] Q54 (C16, spec/08) Which state the indicator shows. Proposal, in
  this priority: "error" while any entry in the queue is ERROR (stays
  until it is reset, cancelled or removed; the value stays the batch
  progress); "paused" while the routine is stopped or waits (pause, quota
  wait, retry wait of a broke job) and open jobs remain; "indeterminate"
  while a job runs but its first byte progress has not arrived;
  "normal" otherwise. Cleared when no open job and no ERROR entry is left
  (also when the queue is stopped and emptied). Deliberate differences to
  the old app: clearing instead of a full bar, and the error and paused
  states. Options: (a) as proposed; (b) "error" only for a moment (until
  the next job starts), so the bar shows normal progress again;
  (c) changes (please describe). Recommendation: (a). Decision: (a)
- [x] Q55 (C16, spec/08) Throttling. Proposal: the service sends at most
  4 updates per second (every 250 ms, on the injected scheduler); a
  state change and the clearing go out at once; the latest value is never
  lost (a trailing update follows a dropped one); equal values are not
  sent again. All accounts' uploads of the local machine count. Options:
  (a) as proposed; (b) another rate (please name it). Recommendation: (a). Decision: (a)

## Open questions from C17
Already there: QueuePort.enqueue (one file, one template), editDetails,
execute (start, pause, skip, reset, cancel, move), remove; RunControlPort
startQueue. Missing for the add-videos dialog W3 (analysis/02 U11-U14,
U22): prepare drafts, apply another template, confirm, and editing a
video's notification settings. Old code: AddVideosForm.cs,
TemplateVideoCreator.cs, MainForm.cs:1172-1197.
- [x] Q56 (C17) Where prepared videos (drafts) live. The old dialog runs
  the preparation scripts when files are added and keeps each video's
  script state until "Hinzufügen" (the cleanup script needs it);
  "Abbrechen" drops them without a cleanup. Options: (a) a ManualUploadPort:
  prepare(account, files) evaluates and returns draft values (draft id,
  file, template, account, details, notification settings, move target);
  the core keeps only the script session and the template per draft id;
  applyTemplate(draft ids, template) re-evaluates; confirm(list of draft id
  + edited details + edited notification settings, in the UI's order)
  queues them in that order; discard(draft ids) drops them without a
  cleanup script; drafts not confirmed or discarded are dropped when the
  app ends; (b) prepare runs no scripts, confirm evaluates (the user then
  cannot see or edit the evaluated details before queuing).
  Recommendation: (a). Decision: (a)
- [x] Q57 (C17, QL13) Template of a file with no nearest directory. Old
  dialog: an empty template object (no texts, default values), not the
  default template, although it groups such files under the default
  template's id (TemplateVideoCreator.cs:30-41, AddVideosForm.cs AddVideos).
  Options: (a) the account's default template, as QL13 and the
  AutoUploader (deliberate difference); (b) as in the old app.
  Recommendation: (a). Decision: (a)
- [x] Q58 (C17, DEC Q42f) Publish times in the dialog. Old: one schedule
  per directory with the directory's template, built anew for every "+"
  round; videos get their times in the prepared order (per directory,
  sorted by its search order), reordering does not change them; "T" gives
  each selected video a fresh schedule of the chosen template (so several
  get the same time) and saves that template's suggestion at once, even on
  "Abbrechen"; "Hinzufügen" saves the suggestion of every directory's
  template, also of unused ones. Options: (a) one schedule per template for
  the whole dialog session (shared by all "+" rounds and "T"), start =
  the template's suggestion or the next full hour (Q42g); a draft gets the
  next slot when it is prepared or re-templated; reordering, removing or
  discarding does not give slots back or shift them (the user can edit a
  time); confirm saves the suggestion of each template that gave a slot to
  a confirmed draft; discard saves nothing; (b) as in the old app;
  (c) slots are assigned at confirm in the final order (the dialog shows
  no times before). Recommendation: (a). Decision: (a)
- [x] Q59 (C17, QL12) Files already in the queue or the archive. The old
  dialog does not check, so the same file can be queued twice or uploaded
  again. Options: (a) as in the old app, no check; (b) prepare marks such
  drafts ("already queued" / "already uploaded"), the user decides,
  confirm queues them anyway; (c) prepare leaves them out with a note.
  Recommendation: (b). Decision: (b)
- [x] Q60 (C17, DEC Q49, analysis/02 U22, W5) Editing a queued video's
  notification settings. Q49 left per-video editing to the queue UI.
  Options: (a) EditDetails also carries the notification settings (one
  version check for both, like W5 "Übernehmen"); (b) a separate command.
  Recommendation: (a). Decision: (a)

## Open questions from C18
Settled already: GitHub Releases, SHA-256 plus a detached signature with a
built-in public key, Windows installer / macOS app bundle / Linux "notify
and link" (Q10); check at every start, no Updater settings, the
release-notes setting exactly as in the old app (SC14 (a), which replaces
the plan's "interval"); release notes as HTML per language (Q19).
- [x] Q61 (C18, analysis/07 2.2) Versions. Old: integer parts, missing
  parts count as 0, a non-numeric part throws (so no update).
  Options: (a) numeric parts "1.2.3" with an optional leading "v";
  releases whose tag is not of that form (also pre-releases and drafts)
  are ignored and logged; (b) full Semantic Versioning with pre-releases
  offered only to users who opt in (a new setting). Recommendation: (a). Decision: (b)
- [x] Q62 (C18, ADD 10) An upload is running when the user accepts the
  update (the check runs at start, but the queue or AutoUploader may
  already run, for example started by a startup argument). Options:
  (a) ask "Jetzt installieren" (stops the run; interrupted uploads resume
  after the restart) or "Nach den Uploads installieren" (installs when the
  run ends, like an end action) or cancel; (b) always wait until the run
  ends; (c) refuse while uploads run, ask again at the next start.
  Recommendation: (a). Decision: (a)
- [x] Q63 (C18, ADD 10) Headless run modes (no UI to ask). Options:
  (a) check and log "update {v} available" only, never download or
  install; (b) no check at all; (c) install unattended (a new behavior).
  Recommendation: (a). Decision: (a)
- [x] Q64 (C18, ADD 10, Q10) Split between core and adapters. Proposal:
  outbound ports with plain types: ReleaseSource.latest() -> release
  (version, release notes text per language if published, download and
  checksum and signature locations for this platform, or "notify only"
  with a web link on Linux); UpdateDownloader.download(location) -> local
  file; UpdateVerifier.verify(file, checksum location, signature location)
  -> ok/failed (SHA-256 and the signature check live in the adapter, which
  holds the public key); UpdateInstaller.install(file) -> "started, the
  app must exit" or failed (the per-OS installer or helper does backup and
  rollback, verified in the packaging step). The core decides: compare,
  ask, never install unverified (a failed check deletes the download),
  hand over, then ask the app to exit through an event. Options:
  (a) as proposed; (b) changes (please describe). Recommendation: (a). Decision: (a)
- [x] Q65 (C18, analysis/07 2.5) How the app knows it was just updated.
  Old: the helper starts the app with "showReleaseNotes". With OS
  installers there is no helper to pass an argument. Options: (a) store
  the version of the last start; a start with a newer version shows the
  notes once (besides the old setting, which still shows them at every
  start while on); (b) keep the start argument and let each installer
  pass it (not possible for MSI or a dragged macOS bundle).
  Recommendation: (a). Decision: (a)
- [x] Q66 (C18, analysis/07 2.2) Errors. Old: every check error ends as
  "no update" without a message; a failed download still installs
  nothing and says "Fehler beim Download!". Options: (a) a failed check
  is logged only (the app starts normally); a failed download, a failed
  verification or a failed hand-over shows an error (stable error codes)
  and the app continues; nothing is retried until the next start;
  (b) (a) plus a "try again" in the dialog. Recommendation: (a). Decision: (b)

## Open questions from D1
- [x] Q67 (D1, spec/11 "propose and justify") Data access technology for
  SQLite now and PostgreSQL in D2. Options: (a) Spring's JdbcClient with
  hand-written SQL kept to the portable subset, explicit row mappers in
  the adapter, the same SQL run by the contract tests on both vendors;
  no dialect layer, so nothing to go wrong, more mapping code;
  (b) jOOQ (open-source edition supports SQLite and PostgreSQL): typed
  SQL and dialect rendering, but code generation from a database at
  build time and one more large dependency; (c) Spring Data JDBC: no
  SQLite dialect ships with it, so a custom dialect is needed;
  (d) JPA/Hibernate: SQLite only through a community dialect, heavy for
  this domain. Recommendation: (a). Decision: (a).
- [x] Q68 (D1, analysis/08 1.2) Storing points in time. Options:
  (a) instants as epoch milliseconds (BIGINT) on both vendors; wall-clock
  times (publish times, suggestions) as ISO text plus a zone id;
  (b) instants as ISO-8601 UTC text on both (readable in the file, sorts
  correctly with a fixed format); (c) TEXT in SQLite, TIMESTAMP WITH TIME
  ZONE in PostgreSQL (a documented difference, mapped per vendor).
  Recommendation: (a). Decision: (a).
- [x] Q69 (D1, analysis/08 1.2) Enum columns (privacy, state, search
  order, ...) are TEXT. Options: (a) no CHECK constraints; the adapter
  maps names and rejects unknown values when reading, so a new enum value
  needs no migration (SQLite cannot change a CHECK without rebuilding the
  table); (b) CHECK constraints listing the values. Recommendation: (a). Decision: (a).
- [x] Q70 (D1, spec/06 rule 5) Accounts have no repository yet, but the
  account-owned tables need a foreign key to an account table. Options:
  (a) an account table now (channel id, title, region, mail permission;
  no tokens) and a small AccountRepository port (save, find, list) with
  a contract test, filled by the sign-in steps later; (b) the foreign
  keys to account come in a later migration. Recommendation: (a). Decision: (a).
- [x] Q71 (D1, spec/11 "wrap related changes in transactions") Changes
  over several repositories (for example a finished job moving from the
  queue to the archive). Options: (a) an outbound port with plain types,
  `inTransaction { ... }`, used by the core where several repositories
  change together; the fake just runs the block; each single repository
  call is its own transaction; (b) the wiring wraps every inbound use
  case call in one transaction (the core stays unaware; long-running
  calls such as an upload would then hold a transaction). Recommendation:
  (a).
- [x] Q72 (D1, spec/11) Database file and backups. Options: (a) folder
  "stfu-ok" in the OS application data directory (%APPDATA%\stfu-ok,
  ~/.local/share/stfu-ok (or $XDG_DATA_HOME), ~/Library/Application
  Support/stfu-ok), file "stfu.db", both configurable as application
  properties; before a migration of a non-empty database a consistent
  copy ("VACUUM INTO") goes to backups/stfu-<UTC time>-v<schema
  version>.db; the newest 10 backups are kept; (b) as (a) but every
  backup is kept; (c) another folder name (please give it).
  Recommendation: (a). Decision: (a). Decision: (a).

## Open questions from D2
- [x] Q73 (D2, spec/11 "Tests") The PostgreSQL contract tests need
  Testcontainers, but this machine has neither Docker nor Podman, so I
  cannot run them, and the step cannot be "done". Options: (a) you install
  Docker or Podman here; the PostgreSQL contract and migration tests are
  ITs (failsafe, mvn verify) against the image postgres:18-alpine
  (Testcontainers BOM pinned); a new CI job on ubuntu-latest runs mvn
  verify, so they also run there; (b) as (a), but without the CI job;
  (c) as (a), but the tests run only in CI and I report them as "not run
  locally". A skip when Docker is missing is not offered (CLAUDE.md: never
  skip). Recommendation: (a).
- [x] Q74 (D2, spec/11 "Do not store the password in plain text") The
  credential store (OS keyring, Q11) is built only in E2. Options: (a) D2
  reads the password from the environment variable STFU_DATABASE_PASSWORD
  or from a password file (path in the config file, like Docker secrets);
  the config file never holds it; E2 adds the keyring as a third source
  and the first-run UI writes it there; (b) D2 waits until E2 and reads
  only the keyring (E2 before D2); (c) the password in the config file,
  file readable by the user only, with a warning in the README.
  Recommendation: (a).
- [x] Q75 (D2, spec/11 "small configuration file") Where the database
  choice lives. Options: (a) "database.properties" in the stfu-ok app data
  folder (beside stfu.db), loaded at startup as an optional Spring config
  file; keys stfu.database.vendor = sqlite | postgresql (default sqlite),
  stfu.database.postgresql.host (localhost), .port (5432), .name
  (stfu_ok), .user (stfu_ok), .password-file; the same keys work as
  command-line or environment overrides; the first-run UI later writes
  this file; (b) only Spring properties (application.properties, command
  line, environment), no own file. Recommendation: (a).
- [x] Q76 (D2, spec/11 "clear error messages") Startup with PostgreSQL.
  Options: (a) a failed connection ends the start (no fallback to SQLite,
  so data never lands in the wrong database) with one German message from
  the resource bundle that names host, port, database and user (never the
  password) and the kind of problem: server unreachable, sign-in refused,
  database missing, other (with the driver's message); no automatic backup
  before PostgreSQL migrations (the server is the user's; the README
  points to pg_dump); pool size 10; (b) as (a), but fall back to SQLite
  with a warning. Recommendation: (a).

## Open questions from D3
- [x] Q77 (D3, spec/11 "settings storage") Which settings D3 stores. The
  core already has three groups marked "stored and edited later":
  AutoUploaderSettings (Q30, Q31), UpdaterSettings (Q61, Q65; port and
  fake exist) and PlaylistServiceSettings (Q52). Options: (a) exactly these
  three, each with its own outbound port (load gives the defaults until
  something is saved; save), global, not account-scoped; stored in the
  app_setting table, one key per field (for example
  "autoUploader.stabilityPeriod" = "PT5S": ISO durations, plain text);
  AutoUploaderService and the scanner get the stored values at startup
  instead of the constructor defaults; editing comes with the F views; the
  bandwidth limit stays in memory (Q36); (b) as (a), but one generic
  key-value settings port in the core; (c) also go through analysis/08
  (not in D3's Read list) and add every other setting of the old app now.
  Recommendation: (a).
- [x] Q78 (D3) A stored setting that is invalid (for example a stability
  period below the minimum after a hand edit) or a key the app does not
  know (written by a newer version). Options: (a) an invalid value gives
  that field's default and a log warning naming the key; unknown keys are
  ignored and left in the table; (b) an invalid value ends the start with
  a German message, like Q76. Recommendation: (a).
- [x] Q79 (D3, spec/11 "export of all user data") Scope and trigger of the
  JSON export. Options: (a) a core use case behind a new inbound port
  (export to a path the caller gives) with a new permission tag
  EXPORT_DATA (the local desktop caller has it); it exports every account
  (a fallback copy of the whole installation); it writes atomically (temp
  file in the target folder, then move) and returns the counts per kind;
  the menu entry and file dialog come in an F step (default name
  "stfu-ok-export-<UTC time>.json"), a CLI later; (b) as (a), but only the
  current account; (c) no core port: an adapter-only export.
  Recommendation: (a).
- [x] Q80 (D3, spec/11 "without secrets and resume handles") What the
  export contains. Options: (a) format version, export time and app
  version; per account: the account (channel id, title, region, mail
  permission), templates with every field (scripts, notification flags,
  publish times, planned videos), watch paths, queue entries, archive
  entries; global: the settings groups of Q77. Never: tokens, passwords
  (there are none in the database) and no resume data at all (handle,
  confirmed bytes, file size, modification time, updated at). Not the
  playlist, category and language caches (YouTube gives them again); (b)
  as (a), with the caches. Recommendation: (a).
- [x] Q81 (D3) JSON writing. The core must not depend on a JSON library.
  Options: (a) the core builds the export as plain data types and hands it
  to an outbound port; a new module stfu-adapter-export writes it with
  Jackson 3 (Boot-managed, Kotlin module): UTF-8, pretty-printed, camelCase
  keys in a fixed order, instants as ISO-8601 UTC text, durations ISO,
  wall-clock times ISO plus zone id, enums by name, null values written
  as null; (b) as (a), but inside stfu-adapter-persistence; (c)
  kotlinx.serialization instead of Jackson. Recommendation: (a).
- [x] Q82 (D3, spec/11 "open point", docs only) Where the two proposals
  (importing the old JSON files into the default account, moving from
  SQLite to PostgreSQL) go, and what I may read for them. The import
  proposal needs the old file formats, which are in analysis/08 1.3 and
  the legacy model classes, both outside D3's Read list. Options: (a) a new
  docs/analysis/10-import-and-move-proposals.md; for it I may read
  analysis/08 (sections 1.2 and 1.3) and the legacy JSON model classes;
  the README keeps a short pointer; (b) only extend the README paragraph,
  from spec/11 alone, without the old formats. Recommendation: (a).

## Open questions from E1
Context: a throw-away spike (not committed) with Kotlin 2.5.0 showed that
sessions with shared variables (SC13) need the K2 REPL compiler. Variables
and functions carry over between snippets; a compile or runtime error does
not break later snippets; `providedProperties` is not supported, but the
constants can come from a host object, so compiled code does not depend on
their values; compiled snippets can run again in a new session, also
continuing one, so a compile cache keyed by the chain of sources works.
Compile time: about 1.2 s cold, 50-150 ms warm.

- [x] Q83 (E1, spec/04 "Kotlin Scripting host API", SC13) Session engine.
  The stable host API (BasicJvmScriptingHost) runs one script at a time,
  without shared variables. The K2 REPL compiler, the only way to share
  them, is public only in an `impl` package in 2.5.0 (experimental, may
  change with any Kotlin update). Options: (a) the K2 REPL behind the
  ScriptPort in a new module stfu-adapter-script, on the project's Kotlin
  version; the adapter tests catch breakage on updates; (b) the stable host
  API only, each run a separate script: variables of the preparation
  script or earlier blocks are not visible (deliberate difference to the
  old app and SC13); (c) the stable host API, re-running the preparation
  script and all earlier blocks before each block (side effects repeat,
  slow). Recommendation: (a).
- [x] Q84 (E1, DEC Q7, Q39g) Timeout. JDK 25 cannot stop a thread; a script
  that ignores interruption keeps running in the background until the app
  ends (scripts run in process, Q7). Options: (a) 10 s for each run
  (preparation script, each code block, cleanup script), application
  property `stfu.scripts.timeout` (at least 1 s); on timeout the thread is
  interrupted and left (daemon), and the session is spoiled: its later runs
  give a runtime error "an earlier script of this video timed out" without
  running; (b) as (a) with 30 s; (c) as (a), but the session stays usable
  (a runaway thread may still change its variables). Recommendation: (a).
- [x] Q85 (E1, ADD 1, analysis/06 1.7) Names of the built-in functions and
  default imports. Old scripts do not compile as Kotlin anyway (Q15).
  Options: (a) the old names and parameters: ReadFile(path),
  FindNumber(input, numberToFind = 1), RemoveLeadingZeros(input); default
  imports java.io.* and java.nio.file.* (the old scripts had System.IO);
  ReadFile reads UTF-8 and drops a BOM, gives "" for a missing file, other
  I/O errors are runtime errors (empty result and log, QL14); (b) as (a),
  with Kotlin names readFile, findNumber, removeLeadingZeros; (c) both
  spellings. Recommendation: (a).
- [x] Q86 (E1, SC10; SPEC-CHANGES.md is not on E1's Read list, so if SC10
  is already decided, point me to it) FindNumber. Old: digits by
  char.IsDigit (also non-ASCII), at most one decimal separator of the
  current culture anywhere in the run: "Teil 3, Folge 4" gives "3,", "Folge,
  4" gives ",", "-7" gives "7". Options: (a) port exactly, with the
  separator of the app's UI locale (German ","), every example of
  analysis/06 1.7 as a characterization test; (b) fix it (deliberate
  difference, like Q27): digits 0-9 only, "," or "." count only between
  two digits, no lone separator; "Teil 3, Folge 4" gives "3" then "4";
  (c) as (b), but only "," as separator. Recommendation: (b).
- [x] Q87 (E1, DEC QL2, Q39d) Extra JAR paths. Old: a DLL path relative to
  the working directory, an assembly name, or the GAC (Windows). Options:
  (a) absolute paths; a relative path is resolved against the stfu-ok app
  data folder (beside stfu.db, Q72); an entry that is not a readable JAR
  is logged (WARNING with template and path) and skipped, the rest runs;
  path, size and modification time of each JAR are part of the compile
  cache key; (b) as (a), relative to the working directory like the old
  app; (c) absolute paths only, relative entries logged and skipped.
  Recommendation: (a).

## Open questions from E2
- [x] Q88 (E2, DEC Q11, Q13) Keyring library on Linux. Checked in a
  throw-away spike on this KDE desktop (ksecretd offers
  org.freedesktop.secrets): java-keyring 1.0.4 (last release 2023-08) uses
  secret-service 1.8.1 on dbus-java 4.2.1 and stores, reads and deletes.
  With dbus-java 5.2.2 (checked in B1 for the taskbar adapter, Q13) it
  fails with "No available keyring backend found", the B1 failure.
  secret-service 3.0.0-alpha (2026-06, dbus-java 5.2.0) stores and reads,
  but its delete threw a SecurityException although the item was gone,
  and its simple API is deprecated for removal. Options: (a) java-keyring
  for Windows (Credential Manager) and macOS (Keychain); on Linux an own
  small Secret Service client on dbus-java 5.2.2 (session bus, "plain"
  session, so the secret crosses only the user's own bus; search, create
  or replace, unlock prompt, delete); java-keyring's Linux dependencies
  excluded, one dbus-java version in the app; (b) java-keyring everywhere
  and dbus-java pinned to 4.x for the whole app, the taskbar adapter
  included (last 4.x release 4.3.1); (c) java-keyring for Windows and
  macOS, secret-service 3.0.0-alpha on Linux. Recommendation: (a).
- [x] Q89 (E2, spec/06 rules 3 and 4) Port shape. Options: (a) an outbound
  port CredentialStore with plain types: save(key, secret), load(key)
  gives the text or null, delete(key), deleteAll(account id); a key is an
  account id, or none for global secrets (PostgreSQL password Q74,
  playlist service password Q52), plus a name such as "google-oauth";
  secrets are opaque text (E3 serializes the tokens); a fake in the
  testkit; one contract test for the fake, the file fallback and the OS
  adapter; OS entries under service "stfu-ok", account
  "<account id or global>/<name>"; a new module stfu-adapter-credentials;
  (b) as (a), but account-scoped keys only, global secrets later.
  Recommendation: (a).
- [x] Q90 (E2, DEC Q11) Fallback file and machine-bound key. Options:
  (a) one file "credentials.enc" in the stfu-ok app data folder (Q72),
  AES-256-GCM, rewritten atomically (temp file, then move), POSIX
  permissions 600 where supported; key by HKDF-SHA256 (JDK 25 KDF API, no
  new dependency) from the OS machine id (Linux /etc/machine-id, Windows
  MachineGuid from the registry, macOS IOPlatformUUID) plus the OS user
  name, with a random salt stored in the file; a file that cannot be
  decrypted (other machine, changed id, damaged) is renamed to
  "credentials.enc.unreadable-<UTC time>", logged at WARNING, and the
  store starts empty (the user signs in again); (b) as (a), but the key is
  a random key file beside it (not machine-bound; protects only against
  copying the one file); (c) as (a), but Windows uses DPAPI (bound to the
  user by the OS) instead of the machine id. Note: as the README says,
  scripts can read any file, so the fallback stops casual reading and
  copying to another machine, not code running as the user.
  Recommendation: (a).
- [x] Q91 (E2, spec/06 rule 4 "fall back cleanly and tell the user")
  Choosing the store. Options: (a) at startup the OS store is probed once
  (connect and search, no write); if it is unavailable, the file is used
  for this run, logged at WARNING with the reason (never a secret), and a
  status (OS store, or file fallback with the reason) is offered through
  a query on an inbound port, so the UI (F) shows a German notice; the
  message keys are added now. Reading looks in the active store, then in
  the other one if it is reachable; an entry found only there is moved to
  the active store (so a keyring that comes back takes the entries over);
  delete removes from both. A locked keyring whose unlock prompt the user
  refuses is an error of that call, never a silent fallback; (b) as (a),
  without moving entries between the stores (switching means signing in
  again); (c) no automatic fallback; the user turns the file on in the
  settings. Recommendation: (a).
- [x] Q92 (E2, DEC Q74 "E2 adds the keyring") PostgreSQL password from the
  credential store. Options: (a) a third source after the environment
  variable and the password file: global entry "postgresql-password",
  read through the credential store (OS store or fallback file) before
  the data source is built; writing it comes with the first-run UI (F);
  (b) as (a), but before the password file; (c) not in E2, with the F
  settings view. Recommendation: (a).
- [x] Q93 (E2, CLAUDE.md contract tests, CI) Testing the real OS stores.
  The OS adapter needs a real keyring: it works here (Linux, KDE); CI runs
  unit tests on ubuntu, windows and macos, and ubuntu-latest has no Secret
  Service. Options: (a) the OS adapter's contract test is an IT (mvn
  verify) under a separate service name "stfu-ok-test" that removes its
  entries; the Linux CI verify job starts an unlocked gnome-keyring-daemon
  inside dbus-run-session; the Windows and macOS CI jobs also run verify
  for this one module (Credential Manager and the login keychain exist
  there); locally only Linux runs, and I report Windows and macOS as "CI
  only, not seen"; (b) as (a), without the Windows and macOS CI part;
  (c) no automatic test of the OS adapters, a manual check list instead.
  Recommendation: (a).

## Open questions from E3
Checked 2026-12-10 (Google's docs and Maven Central): youtube
v3-rev20261204-2.9.3, gmail v1-rev20261201-2.9.3, google-api-client 2.9.3,
google-http-client 2.2.1, google-oauth-client(-jetty) 1.39.0 (last release
2025-05; despite its name it no longer pulls in Jetty, its receiver uses the
JDK HTTP server), google-auth-library 1.59.0 (2026-12). Desktop apps keep
the loopback redirect (127.0.0.1, random port); out-of-band is gone. Apps
in "Testing" with external users get refresh tokens that expire after 7
days (unless they ask only openid/email/profile). gmail.send and the
YouTube scopes are "sensitive": a public app needs Google's verification
(privacy policy, demo video, justification, about 10 days), no third-party
audit; unverified apps show a warning and are capped at 100 users.
- [x] Q94 (E3, spec/05 Library) OAuth library. Options: (a)
  google-oauth-client 1.39.0: AuthorizationCodeInstalledApp-style flow with
  PKCE, LocalServerReceiver, and its DataStore implemented on the
  credential store port (what the plan names and Google's Java samples
  use); (b) google-auth-library 1.59.0 (actively released): UserAuthorizer
  with its TokenStore on the credential store port and an own loopback
  receiver on the JDK HTTP server; the YouTube client gets the credentials
  through HttpCredentialsAdapter. Recommendation: (a); (b) if you prefer
  the library that is still released.
- [x] Q95 (E3, spec/05 "client ID and secret must not be committed") Whose
  Google Cloud project and where its client comes from. Options: (a) your
  project; for now a developer supplies the desktop client through the
  environment variables STFU_GOOGLE_CLIENT_ID and
  STFU_GOOGLE_CLIENT_SECRET or the property stfu.google.client-file (the
  client JSON downloaded from the console, outside the repository); how
  releases get it is decided in G; without a client, sign-in reports a
  clear "not configured" error; (b) every user creates an own project and
  enters client id and secret in the settings (secret in the credential
  store); (c) (a) as the default, and a user may override it as in (b).
  Impact: as long as your project is in "Testing", only listed test users
  can sign in and must sign in again every 7 days; "In production" without
  verification works for up to 100 users with a warning screen. A desktop
  client secret is not confidential (Google says so); PKCE is used and the
  secret is treated like the client id. Recommendation: (a).
- [x] Q96 (E3, DEC Q2, spec/06 rule 9) Account, channel and brand accounts.
  My understanding, to verify with a real sign-in (I have no client here):
  with YouTube scopes Google asks which channel (personal or brand
  account) the app may use, and the token acts for that one channel;
  channels.list(mine=true) then returns only it. So one Google identity
  with several channels needs one sign-in per channel, and Q2 (b) "channel
  per template" cannot work with one token. Options: (a) an account is one
  authorized channel: AccountId = the channel id from channels.list(mine)
  after sign-in, title and region stored (Q70); a template's account is
  its channel; signing in to the same channel again re-authorizes it;
  (b) keep Q2: AccountId from OpenID "sub" (adds the openid scope), list
  the identity's channels, and ask for another sign-in when a template
  picks a channel the token does not cover. Recommendation: (a) (changes
  Q2).
- [x] Q97 (E3, ADD 7, DEC QL7, Q70 "mail permission") Mail authorization.
  A brand account has no Gmail, and the old app sent mail with the same
  login. Options: (a) mail is a separate, optional authorization per
  account: requested only when the user turns mail notifications on, scope
  gmail.send only, the user picks the Google login whose Gmail sends (it
  may differ from the channel's), token under its own credential entry
  ("google-mail"), the account's mail permission set when it succeeds;
  (b) one sign-in with YouTube and gmail.send together, as the old app
  (fails for brand accounts). Recommendation: (a).
- [x] Q98 (E3, DEC Q20) Scopes. Upload, change details, thumbnails,
  playlists and reading the own channel together need
  ".../auth/youtube" (youtube.upload alone cannot change details or add
  to playlists; youtube.force-ssl is as broad and also allows deleting).
  Options: (a) the one scope youtube for the channel sign-in, gmail.send
  for mail (Q97); (b) youtube.upload plus youtube (same rights, two lines
  on the consent screen). Recommendation: (a).
- [x] Q99 (E3, spec/05 Network, spec/06) Sign-in use cases, timeouts,
  proxy. Options: (a) E3 also builds the core: an outbound authorization
  port (start a sign-in: authorization URL and a local receiver; finish it
  by the receiver or by a pasted redirect URL, Q4; cancel; sign out with
  token revocation at Google, then the local token is deleted even if
  revoking fails) and an inbound account port (sign in, re-authorize, sign
  out, list accounts with their state) using SingleAccountPolicy, saving
  the account (Q70) and refreshing its playlists after sign-in (Q50); the
  views come in F. Network: connect timeout 20 s, read timeout 60 s
  (application properties; E4 tunes uploads); the JVM default proxy
  selector with java.net.useSystemProxies=true set at startup, so OS proxy
  settings apply; -Dhttps.proxyHost/-Dhttps.proxyPort still override; no
  proxy login in v1; (b) E3 builds only the adapter, the use cases come
  with F. Recommendation: (a).
- [x] Q100 (E3 test list, spec/06 "sees which account is connected", DEC
  Q97) Showing the mail login. With gmail.send alone the app cannot read
  the Gmail address it sends from (users.getProfile needs a read scope).
  Options: (a) the mail sign-in also asks for the basic scopes "openid
  email" (not sensitive, no verification) and stores the address to show
  it; (b) only "Gmail connected" is shown, without the address.
  Recommendation: (a).
- [x] Q102 (E6a, DEC Q51) Adding a video that is already in the playlist.
  Q51 assumed a second add to the same playlist gives a duplicate entry,
  as in the old app. Google's error list for playlistItems.insert now
  names 409 videoAlreadyInPlaylist, so YouTube may refuse it instead.
  Options: (a) treat 409 videoAlreadyInPlaylist as success (the video is
  in the playlist; logged at INFO); (b) treat it as a rejected step
  (UPLOAD_FAILED, B4), the job ends with an error. Other playlist errors
  (404 playlistNotFound, 403 playlistContainsMaximumNumberOfVideos) are
  rejected steps like any other 4xx (B4). Recommendation: (a).
- [x] Q103 (E6b, SC2) Thumbnail check rules. SC2 decided "upload unchanged
  plus a check (format, size limit)". analysis/03 assumed JPEG, PNG, GIF,
  BMP up to 2 MB; Google's thumbnails.set page now says JPEG or PNG
  (image/jpeg, image/png, application/octet-stream), at least 4 bytes, at
  most 50 MiB, but 2 MiB for videos in the Movies category (400
  invalidImage, 413 uploadTooLarge). Options: (a) JPEG or PNG recognized
  by content (not by extension), 4 bytes to 2 MiB, safe for every video;
  (b) JPEG or PNG by content, 4 bytes to 50 MiB, YouTube's own 400/413
  answers mapped to the same error; (c) no own check, only YouTube's
  answers mapped. Recommendation: (b).
- [x] Q104 (E6b) A thumbnail that fails the check or that YouTube refuses
  (including 403 forbidden: the channel may not set custom thumbnails).
  The video is already uploaded at that point. Options: (a) the thumbnail
  step is rejected without retry with a new error code THUMBNAIL_REJECTED
  (German text from the bundle, the reason in the log), and the job ends
  with an error like any rejected step (B4); (b) as (a), but the job goes
  on with details and playlist and ends successful with the error code
  kept as a notice on the archive entry (needs a "done with notice"
  state in the core). A missing thumbnail file stays a skipped step, as
  in the old app (C7). Recommendation: (a).
- [x] Q105 (E6b, SC2, DEC Q12) Thumbnail previews for display and mail.
  Library: JDK ImageIO plus TwelveMonkeys ImageIO (WebP plugin, Q12),
  scaling with Java2D (bicubic); in a new module stfu-adapter-image behind
  an outbound port with plain types (path, width, height in; PNG bytes or
  "no image" out). Open: (1) scaling: (a) keep the aspect ratio and fit
  into the box (transparent margins), (b) stretch to exactly width x
  height like the old app (ThumbnailLoader.cs:65-88); (2) a missing or
  unreadable file: (a) the port returns "no image" and the UI (F) or the
  mail (E7) shows its own placeholder text, (b) a bundled placeholder
  image like the old "Kein-Thumbnail.png" (ThumbnailLoader.cs:41), which
  puts German text into an image. Recommendation: (1a), (2a).
- [x] Q106 (E6c, analysis/03 3.2) Categories and languages. The old app
  loaded them only after a sign-in, never refreshed them, used the OS
  language for names, and had hard-coded German fallback lists. Options:
  (a) like the playlists (Q50): per account, replaced as a whole only by
  a successful refresh (a failure keeps the old list and returns an error
  code); refreshed after sign-in, at start for every account and on
  demand; categories for the channel's region (Account.region, "DE" when
  unknown), only assignable ones; names in the app's UI language (now
  "de", later the chosen language, Q3); languages sorted by name; stored
  in the database (account-scoped, not exported, Q80); no hard-coded
  fallback lists: without a loaded list the editor shows the stored id;
  (b) as (a), but with the old hard-coded German fallback lists (14
  categories, about 80 languages) when nothing is loaded; (c) as the old
  app: load only after sign-in, never refresh. Recommendation: (a).

## Open questions from E7
- [x] Q107 (E7, SC15) SC15 (accepted) shapes the mail content, but
  docs/SPEC-CHANGES.md is not in E7's Read list, so E7 has not read it.
  Options: (a) E7 may read SC15 and follows it; where SC15 and Q108-Q111
  differ, SC15 wins; (b) E7 follows only Q108-Q111. Recommendation: (a).
- [x] Q108 (E7, analysis/07 1.4) Mail texts and layout. Proposal: German
  bundle texts in "du" form as in the old app (the sign-in page uses
  "Sie"); subjects as the old app; HTML layout as the old app (colored
  header box per event with thumbnail and title, "Hallo {channel title},",
  event text, table Titel / Sichtbarkeit / Veröffentlichung am /
  Beschreibung / Tags except for "failed", closing); every value
  HTML-escaped, line breaks in the description as <br>; Sichtbarkeit in
  German (Öffentlich, Nicht gelistet, Privat); publish time dd.MM.yyyy
  HH:mm in the system zone or "keine Veröffentlichung geplant";
  description cut to 497 characters plus "..." when longer than 500 (old);
  tags joined with ", "; the failed mail names the job error's German text
  (below) instead of the old "errors" folder hint; no video link (the
  notification carries no video id). Open: (1) greeting needs the channel
  title: the adapter reads it through AccountRepository by account id
  (empty title: "Hallo,"); (2) closing: (a) the old "Vielen Dank, dass du
  mein Tool benutzt!" and "strohi", (b) no personal signature, only
  "Diese Mail hat stfu-ok verschickt."; (3) job error texts (the F views
  will reuse them): UPLOAD_FAILED "Der Upload ist auch nach mehreren
  Versuchen fehlgeschlagen.", AUTHORIZATION_FAILED "Die Anmeldung für
  den Kanal ist abgelaufen oder wurde widerrufen. Melde den Kanal neu
  an.", VIDEO_FILE_MISSING "Die Videodatei wurde nicht gefunden.",
  THUMBNAIL_REJECTED "YouTube hat das Thumbnail abgelehnt (erlaubt sind
  JPEG oder PNG bis 50 MiB). Das Video selbst ist hochgeladen."
  Recommendation: proposal as written, (1) yes, (2a), (3) as written.
- [x] Q109 (E7, DEC Q105) Thumbnail in the mail. Gmail's web client does
  not show images given as data: URIs, which the old app used. Options:
  (a) the 192x108 preview from ThumbnailPreviewPort as an inline image
  (multipart/related, Content-ID), "Kein Thumbnail" as text in the box
  when there is no image (Q105 2a); (b) data: URI as the old app (may not
  show in Gmail); (c) no image. Recommendation: (a).
- [x] Q110 (E7, ADD 7) Sending. The port promises to return at once; the
  old app sent synchronously on the calling thread. Options: (a) the
  adapter queues each mail to one background thread (in order) and
  returns Done; failures (no mail login, no client, authorization
  required, quota, other HTTP or network errors) are logged at WARNING
  with event and video file, never the receiver or a token; nothing is
  retried; at shutdown it waits at most 30 s for queued mails, then logs
  how many were dropped; (b) synchronous on the core thread with the
  network timeouts (blocks uploads up to 60 s per mail). Recommendation:
  (a).
- [x] Q111 (E7, DEC Q12) Where the Gmail adapter lives. Library:
  google-api-services-gmail (users.messages.send with "raw") plus Jakarta
  Mail (Angus) only to build the MIME message, no SMTP. Options: (a) in
  stfu-adapter-youtube next to GoogleAuthorization (which already holds
  the mail login, withMail), so all Google client libraries stay in one
  module; (b) a new module stfu-adapter-mail that depends on
  stfu-adapter-youtube. Recommendation: (a).
- [x] Q112 (E7, SC15) SC15 wants the failed mail to name the log folder,
  but the app logs only to the console. Options: (a) E7 configures file
  logging into "logs" in the stfu-ok app data folder (beside stfu.db,
  Spring Boot rolling file) and the failed mail names that folder; (b) no
  path in the mail, file logging later; (c) block E7. Recommendation: (a).

## Open questions from E9
- [x] Q113 (E9, spec/07 Architecture, DEC Q31a-e) What E9 builds. The plan
  says "polling adapter" and spec/07 wants a polling implementation of
  DirectoryChangeSource with a selection component in the adapter layer.
  But since C6a (DEC Q31a-e) the core polls itself: when watch() gives
  Failed, AutoUploaderService scans the directory through FileSystemPort
  every polling interval, reports the mode POLLING, and switches native
  directories to polling after misses. A polling DirectoryChangeSource
  would never fail, so the core would report NATIVE for a polled directory
  and run safety rescans on top of the polling. Also, production has no
  real FileSystemPort adapter yet (only InMemoryFileSystem in tests), so
  the core's polling cannot run on real directories.
  Options: (a) E9 builds the real FileSystemPort adapter on java.nio that
  the core's polling runs on (FileSystemPortContract against real
  temporary directories), plus an integration test of the AutoUploader in
  polling mode on real temporary directories (large file copied slowly,
  directory deleted or renamed, many files at once) and the
  DirectoryChangeSource contract in the testkit (real temporary
  directories) for E10's native adapters; no polling DirectoryChangeSource;
  E10's selection component chooses only among native mechanisms and gives
  Failed to let the core poll. (b) As spec/07: a polling
  DirectoryChangeSource adapter plus selection in the adapter layer; this
  reopens Q31 (the core's polling and mode reporting would have to move or
  be duplicated). (c) Drop E9 and do the real FileSystemPort in E10.
  Recommendation: (a), and rename E9 to "File system adapter and polling
  on real directories".

## Open questions from E12 (owner request: two more end actions)
The owner asked (2026-12-13) for two more end actions: "run command line"
(a user-defined command) and "run script" (the user gives the path of a
script, the app runs it). Neither the old app nor spec/ADD 8 has them
(QL9, Q47a: nothing, close, shut down), so this is a new feature. Details
to decide before step E12b:
- [x] Q114 (E12b) What "run script" runs. Options: (a) an OS script file
  (.bat/.cmd/.ps1 on Windows, .sh/.command or any executable file on macOS
  and Linux); (b) a Kotlin script (.kts) through the app's script runtime
  (E1, timeout, no credentials); (c) both. Recommendation: (a); Kotlin
  scripts stay template scripts.
- [x] Q115 (E12b) How the command line runs. Options: (a) through the OS
  shell (Windows `cmd.exe /c <command>`, macOS and Linux `/bin/sh -c
  <command>`), so pipes, variables and quoting work as in a terminal;
  (b) split into program and arguments, no shell. Recommendation: (a);
  like template scripts it is trusted code of the user (Q7).
- [x] Q116 (E12b) How a script file runs (if Q114 a). Options: (a) by its
  type: Windows .bat/.cmd through `cmd.exe /c`, .ps1 through `powershell
  -NoProfile -ExecutionPolicy Bypass -File`, any other type fails with a
  clear reason (no opening through the Windows file association);
  macOS and Linux run the file directly when it is executable, else
  through `/bin/sh`; (b) always through the shell (`cmd.exe /c` or
  `/bin/sh`). Recommendation: (a). Working directory: the script's folder
  (command line: the user's home folder).
- [x] Q117 (E12b) Timing and waiting. Options: (a) at once when the run
  ends (like "close the program"), the app does not wait for the command;
  it keeps running, and the exit code and the last 20 lines of output go to
  the log when the command ends (non-zero at WARNING); a command still
  running when the app closes keeps running; (b) like shutdown: 60 s
  announced and cancellable first, then (a); (c) the app waits up to a
  timeout and kills the command after it. Recommendation: (a).
- [x] Q118 (E12b) Saving. The end action is chosen per run and not saved
  (Q47d). Options: (a) still per run, default "nothing", but the last
  command line and the last script path are remembered (stored setting)
  and prefilled the next time; (b) per run, nothing remembered; (c) the
  end action with its command or script is saved and preselected.
  Recommendation: (a).
- [x] Q119 (E12b) What the command learns about the run. Options: (a)
  nothing; (b) environment variables, for example STFU_UPLOADED,
  STFU_FAILED, STFU_CANCELLED (counts of this run). Recommendation: (a)
  for v1, (b) can come later without breaking anything.
- [x] Q120 (E12b) Checks before the run starts. Options: (a) an empty
  command or a script path that is no readable file refuses the start
  with a German error (new codes END_COMMAND_MISSING, END_SCRIPT_MISSING);
  a script that vanished by the end fails at that time and is logged;
  (b) no checks, failures only at the end. Recommendation: (a).
  Also: both actions work in every run mode (later CLI too), and the
  exit and output are never shown in a dialog, only logged (UI in F9).
- [x] Q121 (E12b) Owner's requirement (2026-12-13): both actions get an
  option "close the app when the command line / script starts". Then the
  app starts the command, closes itself at once like "close the program"
  (DEC H2), and the command keeps running on its own; its exit code can no
  longer be logged. Open detail: its output, which the closed app cannot
  read (a command writing into a closed pipe may be ended by the OS).
  Options: (a) the output goes to a file in the "logs" folder of the app
  data folder (Q112), named end-action-<UTC time>.log, the start is logged
  with that name; (b) the output is discarded. Without the option, Q117
  applies (output read, last 20 lines logged). The option is remembered
  with the command and the script path (Q118 a). Recommendation: (a).

## Open questions from E13 (Updater adapters)
Decided so far: GitHub Releases, SHA-256 plus a detached signature checked
with a built-in public key, Windows installer, macOS app bundle, Linux
"notify and link" (Q10); ports as in Q64. Packaging (G1-G3) does not exist
yet, but E13 must be "verified in packaged builds" and depends on choices
made there.
- [x] Q122 (E13) Order with packaging. Options: (a) split: E13a now builds
  and tests everything that needs no packaged build (release source,
  download, verification, the per-OS installer adapters against fakes and
  temporary folders, the helper scripts, README checklist); E13b after G3
  verifies the full update in the packaged builds on all three OSs and
  fixes what that shows; (b) move all of E13 after G3. Recommendation: (a).
- [x] Q123 (E13) Signature format. Options: (a) Ed25519 with the JDK's own
  java.security (no dependency): one file SHA256SUMS lists the SHA-256 of
  every asset, SHA256SUMS.sig is the raw Ed25519 signature over it
  (Base64); the release workflow signs with the private key from a GitHub
  secret (openssl); the app verifies the signature first, then the
  asset's checksum; (b) minisign/signify format (needs BLAKE2b, a new
  dependency); (c) OpenPGP via Bouncy Castle (large dependency).
  Recommendation: (a).
- [x] Q124 (E13) The public key. "No keys in the repository" means no
  private keys; the public key has to be built in (Q10). Options: (a) the
  owner creates the key pair (README gives the openssl commands), commits
  only the public key as a resource of the Updater adapter, and stores the
  private key as a GitHub Actions secret; until a public key is committed,
  the adapter treats every release as "notify only" (link, no install);
  tests use a test key pair generated at test time; (b) the public key is
  passed by the build (property), never committed. Recommendation: (a).
- [x] Q125 (E13) Release assets. Options: (a) per platform one asset named
  stfu-ok-<version>-<os>-<arch>.<ext> (os windows, macos, linux; arch x64,
  aarch64) plus SHA256SUMS and SHA256SUMS.sig; release notes as assets
  release-notes-<language>.html (Q19), the release body is ignored; a
  release without an asset for this OS and architecture, or without the
  two checksum files, is offered as "notify only" with its web page;
  (b) other naming (please give it). Recommendation: (a).
- [x] Q126 (E13) GitHub access. Options: (a) the public REST API without
  sign-in (GET /repos/{owner}/{repo}/releases, 60 requests per hour per
  address, one per start is enough) through the JDK's HttpClient with the
  system proxy (Q99) and the network timeouts of Q99; repository as
  property stfu.updater.repository, default strohitv/stfu-ok; rate limit
  or network errors are a failed check (logged only, Q66); (b) through
  Google's HTTP client like the YouTube adapter. Recommendation: (a).
- [x] Q127 (E13, G1) Windows install. A per-machine install in "Program
  Files" needs administrator rights for every update. Options: (a) jpackage
  per-user installer (--win-per-user-install, .msi with a fixed upgrade
  UUID), so updates need no administrator; the helper is a PowerShell
  script written to the temp folder and started detached: it waits until
  the app's process id has ended, runs `msiexec /i <file> /passive`, and on
  success starts the app with the release notes; msiexec rolls back a
  failed install by itself; (b) per-machine .msi with a UAC prompt at each
  update; (c) .exe installer. Recommendation: (a).
- [x] Q128 (E13, G3) macOS install. Options: (a) the asset is a .zip of
  stfu-ok.app; the helper is a shell script started detached: waits until
  the app's process id has ended, renames the running bundle to
  stfu-ok.app.old in the same folder, unpacks the new bundle with `ditto -x
  -k`, removes the quarantine attribute, starts the new app with the
  release notes, deletes the backup on success and restores it on any
  failure; a bundle folder the user cannot write to (for example
  /Applications of another user) gives "install failed" with the hint to
  update by hand; (b) a .dmg that the user installs by hand (then macOS is
  "notify only" too). Recommendation: (a). Code signing and notarization
  stay with packaging (G3).
- [x] Q129 (E13) Download place and cleanup. Options: (a) folder "updates"
  in the stfu-ok app data folder (Q72); one download at a time; a failed
  verification deletes it (Q64); the helper deletes the installer after a
  successful install; at start the app deletes leftovers older than 7
  days; (b) the system temp folder. Recommendation: (a).
- [x] Q130 (E13) Restart after the update. The old helper started the app
  with "showReleaseNotes". Options: (a) the helper starts the new version;
  the release notes come from the stored "last started version" (Q65), so
  no argument is needed; a failed install leaves the old version, which
  the helper starts again, and the failure is written to
  logs/updater-<UTC time>.log; (b) the app is not restarted; the user
  starts it. Recommendation: (a).

## Open questions from F1 (UI foundation)
- [x] Q132 (F1) JavaFX version. Options: (a) OpenJFX 27.0.1.1, the latest
  stable release; it needs JDK 25 (class files are version 69), and it
  ships a headless glass platform, so FXML views can be loaded in tests
  and on CI without a display; (b) OpenJFX 25.0.1 (same number as the
  JDK, no headless platform, tests would need Xvfb on Linux CI).
  Recommendation: (a). Artifacts javafx-controls, -fxml, -swing from Maven
  Central with the OS classifier of the build machine (CI builds per OS).
- [x] Q133 (F1) Module. Options: (a) a new inbound adapter module
  stfu-adapter-ui (package ink.stroh.stfuok.adapter.ui) with the Swing
  host, FXML views, controllers, view models, components and the UI
  bundle; the app module only wires it; (b) put it into
  stfu-adapter-desktop (taskbar, notifications). Recommendation: (a).
- [x] Q134 (F1) Start and close. Options: (a) in run mode DESKTOP the main
  window (JFrame with one JFXPanel) opens after the Spring context is
  ready; property stfu.ui.enabled (default true, false in the existing
  ITs) turns it off; closing the window closes the app through
  ApplicationExit like "close the program"; the window has only the
  title and an empty content area from the bundle until F2+ fill it;
  window size and position are not stored yet; (b) closing only hides
  the window (tray icon), please describe. Recommendation: (a).
- [x] Q135 (F1) Bundle and existing texts. Options: (a) one UI bundle
  i18n/messages (messages.properties is German and the base; a new
  language is messages_<lang>.properties) loaded with
  ResourceBundle.Control.getNoFallbackControl(FORMAT_PROPERTIES), so the
  JVM default locale is never used as a fallback; F1 also adds the German
  texts for every message key the core already defines (31 error.* keys,
  credentials.fileFallback and the other keys of the ports), written by
  me and reviewed by you in the diff; the missing-key test covers FXML,
  controller code and these core keys; (b) the same, but the core keys
  get their German texts in the step of the view that shows them.
  Recommendation: (a).
- [x] Q136 (F1) The other adapter bundles (i18n/desktop, mail, youtube,
  credentials, persistence) are loaded with a fixed Locale.GERMAN today.
  Options: (a) F1 leaves them, but the quality checks (missing keys,
  extra or missing keys in other languages) cover every bundle under
  i18n/; using the one active locale in them comes with a later language
  step; (b) F1 moves them to the active locale through a small port now.
  Recommendation: (a).
- [x] Q137 (F1) The one place for the locale. Options: (a) one UiLanguage
  bean, fixed to "de" in F1 (it replaces UseCaseConfiguration.UI_LANGUAGE);
  storing the user's choice in the settings and a language selection come
  when a second language exists (a line is added to F3); a change needs a
  restart, live switching is only explained in the README; (b) F1 stores
  the language as a setting now (repository, export), still only German.
  Recommendation: (a).
- [x] Q138 (F1) Tests that need a display. FXML loading, components and
  the i18n checks run on the headless platform (Q132). The Swing host
  with JFXPanel needs a real AWT display. Options: (a) its logic is unit
  tested through a seam, plus one IT (SwingHostIT) that opens and closes
  the real window; Linux CI runs that IT under xvfb-run, Windows and
  macOS runners have a display; (b) no IT for the real window, only a
  manual checklist in the README. Recommendation: (a).

## Open questions from F2 (upload queue view)
- [x] Q139 (F2) Thumbnails in the queue. ThumbnailPreviewPort is outbound,
  controllers may use inbound ports only, and JavaFX's Image cannot read
  WebP (DEC Q105 chose ImageIO with TwelveMonkeys). Options: (a)
  QueuePort.thumbnail(caller, entryId, width, height) gives the PNG
  preview of the entry's thumbnail (Permission READ) or null; the UI loads
  it on a worker, caches it per entry and thumbnail path (at most 200),
  and shows "Kein Thumbnail" from the bundle when there is none; later
  web or remote clients use the same; (b) a separate inbound preview port
  that takes a file path. Recommendation: (a), by entry id, so no client
  can read any file it names (DEC Q6).
- [x] Q140 (F2) Which actions an entry allows. The rules live in
  QueueEntry.execute. Options: (a) QueueEntryView gets `commands`, the set
  of QueueCommands the entry accepts now, so the UI enables its menu
  without own rules; (b) the UI copies the rules. Recommendation: (a).
- [x] Q141 (F2) The item's menu (analysis/02 C2) on the core commands:
  "Starten" = RETRY, "Pausieren" = PAUSE, "Fortsetzen" = CONTINUE,
  "Überspringen" (check item) = SKIP / UNSKIP, "Zurücksetzen" = RESET,
  "Abbrechen" = CANCEL, "Aus der Liste entfernen" = remove. A version
  conflict or refused command reloads the entry and shows the German
  error text. "Details bearbeiten" comes with the edit dialog (W5, later
  step). Options: (a) as listed; (b) other mapping (please give it).
  Recommendation: (a).
- [x] Q142 (F2) Queue order ("Nach oben schieben" / "Nach unten
  schieben"). The core has no order operation; entries are listed in the
  order they were added. Options: (a) a new step F2b adds a queue position
  (migration for SQLite and PostgreSQL, QueuePort.move up or down, the
  upload routine and the list follow it) and the two menu items; F2 shows
  no move items; (b) drop moving for version 1; (c) do it inside F2 (F2
  gets bigger). Recommendation: (a).
- [x] Q143 (F2) Step and wait display. The old texts: "Upload wird
  gestartet...", "Lade <Objekt> hoch: n %", "Editiere das Video...",
  "Bisher benötigt: ..., verbleibende Zeit: ...", "Warte 01:30 Minuten
  ..." (BROKE), "Warte bis morgen ..." (QUOTA_REACHED). The core gives
  the state and the video progress (confirmedBytes, fileSize) only.
  Options: (a) a new event UPLOAD_STEP_STARTED (entity queueEntry, data
  "step") when a step starts, and `retryAt` in QueueEntryView for BROKE
  and QUOTA_REACHED; the view model formats step, percent, time used and
  time left (from the progress events and an injected clock) and the
  wait; (b) F2 shows state and percent only, the rest later.
  Recommendation: (a).
- [x] Q144 (F2) Scope of the view. Options: (a) main.fxml gets a TabPane
  with the tab "Warteschlange" that holds only the queue list; the run
  controls of that tab come with F9, the other tabs with F4 and F8; the
  list subscribes to the events first, then reads all pages (500 per
  page), then follows QUEUE_ENTRY_ADDED / CHANGED / REMOVED,
  UPLOAD_PROGRESS (and UPLOAD_STEP_STARTED, Q143), applied on the JavaFX
  thread; the background color per state is a CSS style class; (b) F2
  builds the whole main window layout with disabled placeholders.
  Recommendation: (a).

## Open questions from F3 (sign-in and settings views)
- [x] Q145 (F3) Step size. F3 needs a menu bar (main.fxml has none yet),
  the sign-in dialog, sign-out, the mail login, a status bar, a new
  inbound settings port, a new stored setting, a settings dialog and the
  speed limit controls. Options: (a) split into F3a "account" (menu bar
  with the account entries, sign-in dialog, sign-out, mail login, status
  bar), F3b "settings" (port, settings dialog, "made for kids" default)
  and F3c "speed limit" (controls in the queue tab), each with "Gate:
  test list"; (b) keep one step F3, with "Gate: test list". Recommendation:
  (a).
- [x] Q146 (F3) Menu bar (old W1 menu, analysis/02 1.2). Options: (a)
  "Datei" > "Einstellungen...", "Beenden"; "Verwalten" > "Youtube-Account"
  > "Anmelden mit Google", "Verbindung lösen", and "Verwalten" >
  "Mailversand" > "Anmelden mit Google", "Abmelden" (the global mail login,
  DEC Q97); enabling as in the old app ("Anmelden" only without a signed-in
  channel, "Verbindung lösen" only with one); "Templates", "Pfade",
  "Playlists" and "Hilfe / Support" come with their steps; (b) the account
  entries on a tab "Konto" instead of a menu. Recommendation: (a).
- [x] Q147 (F3) Sign-in dialog (old W2) for the current flow
  (AccountPort.startSignIn returns the address; the result arrives as
  ACCOUNT_SIGNED_IN, MAIL_SIGNED_IN or SIGN_IN_FAILED; DEC Q4 allows
  pasting the address the browser shows). The old checkbox "Mailversand
  aktivieren" is gone, because mail is its own login (Q97). Options: (a)
  one modal dialog for both kinds: title "Youtube-Account anmelden" or
  "Mailversand anmelden", the old explanation, the read-only address,
  "Im Browser öffnen" (system browser, UI-local), a field "Adresse aus dem
  Browser einfügen" with "Übernehmen" (finishSignIn), "Abbrechen"
  (cancelSignIn); it closes itself on the success event and shows the
  German error on SIGN_IN_FAILED; (b) without the paste field.
  Recommendation: (a).
- [x] Q148 (F3) Status bar (old "Youtube: <channel>", U4). Options: (a) a
  status bar under the tabs with "Youtube:" and the channel title as a
  link that opens https://www.youtube.com/channel/<channelId> in the
  system browser, "nicht angemeldet" without a channel, and "Mailversand:
  <address>" when a mail login exists (Q100); the view model carries the
  account's display name (spec/06 rule 12); (b) channel title only, no
  link. Recommendation: (a).
- [x] Q149 (F3) Port for the AutoUploader settings. Only the outbound
  AutoUploaderSettingsRepository exists, and the app reads the settings
  once at startup (UseCaseConfiguration). Options: (a) a new inbound
  SettingsPort: `settings` (READ) and `saveSettings` (CHANGE_CONFIGURATION)
  with polling interval, safety rescan interval (null = off), stability
  period, ignore patterns and the "made for kids" default (Q150); a value
  below its minimum gives a new error code INVALID_SETTING (field and
  minimum as parameters); saved values apply at the next start of the app,
  and the dialog says so; (b) as (a), but the AutoUploader takes the new
  values at its next start without an app restart (AutoUploaderService
  reads the repository when it starts). Recommendation: (b).
- [x] Q150 (F3) "Made for kids" default for new templates (DEC B3). No
  storage exists yet. Options: (a) one installation-wide value in
  app_setting (like the other settings, not account-scoped), default
  "no", through the SettingsPort of Q149; (b) per account.
  Recommendation: (a).
- [x] Q151 (F3) Settings dialog. Options: (a) one modal dialog
  "Einstellungen" (from "Datei" > "Einstellungen...") with the groups
  "Ordnerüberwachung" ("Abfrageintervall" in seconds, "Sicherheits-Scan"
  checkbox + minutes, "Wartezeit bis eine Datei fertig ist" in seconds,
  "Ignorierte Dateien" ;-separated patterns) and "Templates" ("Neue
  Templates sind für Kinder gemacht"), spinners with the domain minimums,
  "Speichern" / "Abbrechen"; misses for polling and the miss window stay
  hidden (not in spec/07); German texts written by me for your review in
  the diff; (b) other layout (please give it). Recommendation: (a).
- [x] Q152 (F3) Speed limit (old queue tab: checkbox "Uploadgeschwindigkeit
  pro Job limitieren auf:", number, unit kByte/s, MByte/s, GByte/s,
  TByte/s; BandwidthLimitPort exists, kept in memory, DEC Q35-Q38).
  Options: (a) in the queue tab under the list as in the old app, applied
  at once when changed; (b) in the settings dialog. Recommendation: (a).
- [x] Q153 (F3) Language selection. There is no second language, so the
  F3 line "language selection stored in the settings, once a second
  language exists" (DEC Q137) cannot be built now. Options: (a) move the
  line out of F3 into a new step "F13 Language selection" that waits for
  a second language; F3 completes without it; (b) build the selection now
  with German only. Recommendation: (a).

## Open questions from F4 (paths view)
Found: WatchPathPort has only `add` (defaults of the old app) and `list`;
WatchPathView lacks the move target; there is no update, remove, reorder,
"last detected file" or template list for the UI; AutoUploaderPort has
`markAllAsUploaded` and `directoryModes` (plus DIRECTORY_MODE_CHANGED).
Old app (PathForm.cs): "+" opens a directory chooser and adds the path with
defaults; an existing path or a duplicate is refused silently (:157, only
logged); "Speichern" writes the edit box into the selected entry (:204),
no further checks; "↑" "↓" reorder; "-" and "x" remove without asking
(:182, :301); the dialog is open during a run, saved on close
(MainForm.cs:909); the menu entry needs an account (MainForm.cs:607).
- [x] Q154 (F4) Split. Options: (a) F4a core (port operations, order,
  last detected file, events, migrations, both vendors) and F4b views,
  each with "Gate: test list"; (b) one step with a test-list gate.
  Recommendation: (a).
- [x] Q155 (F4) Port operations. Options: (a) WatchPathPort gets
  `update(caller, UpdateWatchPath)` with every field of WatchPath
  (directory, template, filter, recursive, hidden, inactive, search order,
  move after upload, move target; the WatchPath rules for recursive and
  hidden apply), `remove(caller, id)`, `removeAll(caller, accountId)`, all
  CHANGE_CONFIGURATION; WatchPathView gets the move target; no version
  (like archive entries, Q24e), last write wins; events WATCH_PATH_CHANGED
  and WATCH_PATH_REMOVED; (b) as (a) with a version and CONFLICT like the
  queue. Recommendation: (a).
- [x] Q156 (F4) Checks on add and update. Options: (a) refused with new
  INVALID_INPUT codes and German texts: blank or relative directory
  (WATCH_PATH_INVALID), a directory already watched by the account under
  the case rule of Q26 (WATCH_PATH_DUPLICATE), "move after upload" with a
  blank or relative target (MOVE_TARGET_MISSING), a template that is not
  the account's (TEMPLATE_NOT_FOUND or existing code); an empty filter
  stays allowed (finds nothing); existence is not checked (an unavailable
  directory is handled at run time, Q31d) - deliberate difference to the
  old silent refusal; (b) like the old app: only duplicates and missing
  directories on add, silently. Recommendation: (a).
- [x] Q157 (F4) Order. Ties of the closest-path rule take the directory
  listed first (TemplateSelection.kt:10), and the old app had "↑" "↓".
  Options: (a) a stored position per entry like N1 (migration for SQLite
  and PostgreSQL, filled with the id, new entries at the end) and
  `move(caller, id, UP | DOWN)` with WATCH_PATH_AT_START / _AT_END like
  N6; (b) no reordering (deliberate difference), insertion order stays.
  Recommendation: (a).
- [x] Q158 (F4) Changes during a running AutoUploader. The run reads the
  directories at its start (RunControlService.kt:73). Options: (a) changes
  count from the next run start, like the settings (P4); the view says so
  while a run is active; (b) the running routine applies them at once
  (stop or start watching, rescan). Recommendation: (a).
- [x] Q159 (F4) "Last detected file" (spec/07 UI; the old app had none).
  Options: (a) per directory the file most recently queued by the
  AutoUploader from it, with the time, stored on the watch path
  (migration), shown also after a restart; event WATCH_PATH_CHANGED;
  (b) as (a) but in memory only, empty after a restart; (c) the last file
  seen by the directory's scan or events, queued or not (also duplicates
  and ignored ones), in memory. Recommendation: (a).
- [x] Q160 (F4) Template choice. There is no inbound template query yet
  (TemplatePort comes with F5). Options: (a) a minimal inbound
  TemplatePort now with `list(caller, accountId)` (READ) giving id and
  name in the account's order; F5 extends it; (b) WatchPathPort offers
  the account's template choices. Recommendation: (a).
- [x] Q161 (F4) Layout. Options: (a) as in the old app: a main window tab
  "Zu überwachende Pfade" with a read-only ListView of a WatchPathItem
  component (fx:root: directory, filter, template, Unterverzeichnisse,
  Versteckte, Inaktiv, Verschieben, plus mode and last detected file,
  updated by events), and a modal dialog "Pfade bearbeiten" from
  "Verwalten" > "Pfade..." (enabled only with a connected channel) with
  the list, "+" "↑" "↓" "-" "x", the edit box (path + "Pfad wählen",
  Dateifilter, Template, Inaktiv, Unterverzeichnisse, Versteckte Ordner,
  Reihenfolge, Nach Upload verschieben + Zielordner wählen), "Alle Videos
  als hochgeladen markieren" (old info text), "Speichern" / "Abbrechen";
  "x" asks first (deliberate difference); (b) one tab that lists and
  edits, no dialog. Recommendation: (a).
- [x] Q162 (F4) Mode texts. Options: (a) "Native Überwachung",
  "Regelmäßige Abfrage", "Nicht erreichbar", and "Nicht überwacht" for an
  inactive directory or while no run is active; German texts reviewed by
  you in the diff; (b) other texts (please give them). Recommendation: (a).
- [x] Q163 (F4) Account. Options: (a) the views show and edit the paths
  of the connected channel (SingleAccountPolicy); without one the tab
  shows "nicht angemeldet" and the menu entry is disabled; (b) all stored
  accounts. Recommendation: (a).

## Open questions from F4 (after the answers)
- [x] Q164 (F4) Template of a new path. watch_path.template_id is NOT NULL
  with an enforced foreign key to template (V1__schema.sql, SQLite
  foreign_keys=true), and the empty default template (TemplateId 0) is
  never stored (Template.kt:64). Templates can only be created from F5 on,
  so in the real app no path could be added now. The old app gave a new
  path the default template (id 0, PathForm.cs:163). Options: (a) a path
  may use the empty default template: migration makes template_id
  nullable on both vendors (NULL = empty default template, WatchPath keeps
  TemplateId 0 in the core); "+" adds the path with it; the template combo
  lists "Leeres Standardtemplate" first, then the account's templates; the
  selection already falls back to the empty template (TemplateSelector.kt:19);
  (b) a path needs a stored template; until F5 the dialog shows a hint and
  "+" is disabled. Recommendation: (a).
- [x] Q165 (F4) Export of the last detected file (Q159, Q80). Options:
  (a) not exported: it is run-time state like the caches and resume data;
  the watch path export stays as it is plus nothing; (b) exported with
  each watch path (file and time). Recommendation: (a).

## Open questions from F5 (templates view and script editor)
Found: the core can only read templates (TemplateRepository add, find,
findByAccount, saveNextUploadSuggestion; TemplatePort.list from F4). The
template table has no order column; watch_path.template_id references
template without ON DELETE (V8), upload_job and archive use ON DELETE SET
NULL. TemplateText.isWellFormed checks the structure like the old
ExpressionEvaluator.IsValid (analysis/06 1.8). ScriptPort can only open,
run and close a session (no compile-only check). RichTextFX 0.11.7 with
flowless, undofx 2.1.1, wellbehavedfx 0.3.3 and reactfx 2.0-M5 is in the
local Maven repository (DEC Q12), not yet used by any module.
- [x] Q166 (F5) Split. Options: (a) F5a core (template use cases,
  repository, order migration, events), F5b template window (list, name,
  general and other fields, planned videos, validation), F5c script editor
  (RichTextFX), scripts, extra JAR list and the read-only reference tabs;
  each with "Gate: test list"; (b) one step. Recommendation: (a).
- [x] Q167 (F5) Template operations. Options: (a) TemplatePort gets
  `template(id)` (READ, every field), `create(account, name)` with the
  defaults and the stored "made for kids" default (B3, P3), `update`
  (every field except scripts, extra JARs and the next upload suggestion;
  CHANGE_CONFIGURATION), `updateScripts` (preparation, cleanup, extra JARs;
  EDIT_SCRIPTS), `duplicate` (all fields and planned videos, name
  "<name> (Kopie)", no next upload suggestion), `remove`, `move` up/down
  (stored position like Q157); no version, last write wins; events
  TEMPLATE_ADDED, TEMPLATE_CHANGED, TEMPLATE_REMOVED; (b) as (a) but one
  `update` for everything with CHANGE_CONFIGURATION. Recommendation: (a).
- [x] Q168 (F5) Removing a template. Old app: paths switch to the default
  template. Options: (a) in one transaction its watch paths switch to the
  empty default template (Q164), queue and archive entries lose the
  reference (ON DELETE SET NULL; queued videos keep their evaluated
  details; after a restart their cleanup script is gone, Q39e); "x"
  removes all templates of the account after a question; (b) refuse
  removing a template that a path uses (new error TEMPLATE_IN_USE).
  Recommendation: (a).
- [x] Q169 (F5) Validation. Options: (a) as the old app: saving checks the
  structure of title, description, tags and thumbnail path and refuses
  with INVALID_TEMPLATE naming the fields; code is not compiled; (b) as
  (a) plus a "Prüfen" button that compiles code blocks and scripts without
  running them (new ScriptPort operation in the script adapter); (c) as
  (a) plus "Testen" with a sample file name that evaluates the template
  like a queued video and shows the results (runs the scripts).
  Recommendation: (a) now, (b) or (c) as a later step if wanted.
- [x] Q170 (F5) Planned videos. Options: (a) as the old app (analysis/06
  1.4): tab "Videos planen" with the names ("Dateiname", "Alles
  ausgefüllt"), "+" (name dialog), "-", "x", and the field list ("Feld",
  "Wert") built from the simple placeholders of title, description, tags
  and thumbnail path when the tab opens, dropping values of unused fields;
  a field used only in the description gets a multi-line editor; (b)
  keep values of unused fields. Recommendation: (a).
- [x] Q171 (F5) Window. Options: (a) like the old W6: modal "Templates
  bearbeiten" from "Verwalten" > "Templates..." (only with a connected
  channel); left the list with "+" "↑" "↓" "-" "x" "⁂" (duplicate); right
  "Name", "Speichern", "Verwerfen", "Expertenmodus anzeigen" and tabs
  "Allgemein" (title, description, tags with the old length counters),
  "Sonstiges" (category and language from CategoryLanguagePort, license,
  embedding, statistics, thumbnail path + "...", notify subscribers, auto
  levels, stabilize, made for kids, privacy), "Videos planen", and in
  expert mode "Kotlin-Scripting"; "Veröffentlichung" comes with F6,
  "Playlists" and "Benachrichtigungen" with F7; unsaved changes ask before
  switching or closing (old behavior); German texts of the old window,
  "C#" replaced by "Kotlin"; (b) other layout (please give it).
  Recommendation: (a).
- [x] Q172 (F5) Script editor (DEC Q12, QL16; plan: proposed and approved
  first). Options: (a) RichTextFX 0.11.7 CodeArea (BSD-2-Clause as far as
  I know; to be checked in F5c together with JavaFX 27 and jlink use)
  with own regex-based Kotlin highlighting (keywords, strings, comments,
  numbers) and line numbers; the step stops and asks if a check fails;
  (b) a plain TextArea without highlighting (deviation from QL16).
  Recommendation: (a).
- [x] Q173 (F5) Extra JAR lists. The template keeps `extraJars` as text;
  the global list (Q39d) is not stored yet. Options: (a) per template: one
  path per line, empty lines and lines starting with "//" ignored, plus
  "JAR hinzufügen..." (file chooser, appends a line); the global list
  becomes a stored setting edited in the settings dialog; (b) per template
  as in (a) now, the global list in a later step. Recommendation: (b).
- [x] Q174 (F5) Reference tabs ("Systemfunktionen", "Verwendbare
  Variablen", read-only). Options: (a) German texts from the UI bundle:
  ReadFile, FindNumber, RemoveLeadingZeros in both spellings (Q85) with
  their parameters and the default imports, and the constants file,
  filename, fileext, filenameext, folder, foldername, template with an
  example; (b) generated from the script API at run time.
  Recommendation: (a).

## Open questions from F5 (template recycle bin, owner request Q168)
- [x] Q175 (F5, F14) Final deletion. Options: (a) removing only moves to
  the recycle bin; F14 offers "Wiederherstellen" and "Endgültig löschen"
  (really deletes: its paths switch to the empty default template, queue
  and archive entries lose the reference); nothing is emptied
  automatically; (b) never delete: templates stay hidden forever, the
  bin can only restore; (c) as (a) plus automatic deletion after a number
  of days. Recommendation: (a). Reasons: a restore covers mistakes, while
  a user who deletes on purpose expects the data to be gone (scripts can
  hold private paths or keys); hidden rows would also stay in every
  export and every later migration.
- [x] Q176 (F5) A path whose template is in the bin keeps the reference.
  Options: (a) the AutoUploader and the add-videos dialog treat it like the
  empty default template (no scripts, no publish times) until the template
  is restored; the paths views show "<name> (im Papierkorb)"; (b) the
  binned template is still used unchanged. Recommendation: (a), like a
  file in the Windows recycle bin that programs no longer use.
- [x] Q177 (F5) Queued videos of a binned template. Options: (a) unchanged:
  they keep their details, and after a restart their script session is
  recreated from the binned template, so the cleanup script still runs
  (Q39e); (b) as if the template were gone: no cleanup script after a
  restart. Recommendation: (a).
- [x] Q178 (F5) Operations on binned templates. Options: (a) list, the
  template window and the template choice of the paths dialog show only
  templates not in the bin; template(id) still reads a binned one (for
  F14 and names); update, updateScripts, duplicate and move refuse it with
  TEMPLATE_NOT_FOUND; "x" moves all of the account's templates to the bin;
  (b) other rules (please give them). Recommendation: (a).
- [x] Q179 (F5) Storage. Options: (a) a column removed_at on template
  (epoch milliseconds, NULL = not in the bin; migration for SQLite and
  PostgreSQL); the bin is ordered by it; the position is kept, so a
  restored template returns to its place; (b) a boolean flag without
  time. Recommendation: (a).
- [x] Q180 (F5) Export. Options: (a) binned templates are exported with
  "removedAt" (the export is a backup of the user's data); (b) they are
  left out. Recommendation: (a).

## Open questions from F6 (scheduling views)
Found: the core is ready for both views. TemplatePort.update saves
shouldPublishAt and the publish times, but not the next upload suggestion
(DEC Q167). RunControlPort has startTimes (DEC Q47g) and
startAutoUploader(StartAutoUploader: ignoredThisTime, startOptions per
path, defaultStartOptions, end action, programs). The UI has no start
control yet (F9). F5 put "Sichtbarkeit" in the tab "Sonstiges". JavaFX
has no date-time picker. Legacy: TemplateForm.cs:411-433 (publish
checkbox only for "Privat"), :490-520 ("Täglich" adds seven slots), :770-
822 (+1/-1/+7/-7, never below 0), :1368 (the suggestion is edited
directly); ChooseSingleStartTimeControl.cs and ChooseStartTimesForm.cs
(the global row).
- [x] Q181 (F6) Split and gate. Options: (a) F6a publish tab of the
  template window, F6b start-times dialog, each with "Gate: test list";
  (b) one step with "Gate: test list". Recommendation: (a); the two views
  share nothing but a date-time component.
- [x] Q182 (F6) Editing the next upload suggestion
  ("Veröffentlichungsdatum nächstes Video"). Options: (a) a new
  TemplatePort operation setNextUploadSuggestion(id, local date-time or
  null), CHANGE_CONFIGURATION, saved with "Speichern" like the other
  fields, event TEMPLATE_CHANGED; binned templates refused (Q178); (b) make
  it part of update (changes Q167); (c) read-only in the window.
  Recommendation: (a); Q167 kept it out of update so an editor save cannot
  overwrite a suggestion the AutoUploader advanced meanwhile, and (a) sends
  it only when the user changed the field.
- [x] Q183 (F6) Where "Sichtbarkeit" lives. Options: (a) move it with
  "Video geplant veröffentlichen" to the new tab "Veröffentlichung" as in
  the old W6 (Q171); (b) keep it in "Sonstiges". Recommendation: (a), the
  checkbox depends on it ("Privat" only, else unticked).
- [x] Q184 (F6) Date-time input. Options: (a) an fx:root component
  DateTimeField (DatePicker plus an hour and minute spinner), used by both
  views; (b) a new dependency (for example a third-party picker).
  Recommendation: (a), no new dependency.
- [x] Q185 (F6) Where the start-times dialog opens. The old app opens it
  from the split button "Sofort starten!" > "Zeiten festlegen und
  Autouploader starten", which belongs to F9 (start and stop). Options:
  (a) F6b builds the dialog with its model and a test that opens it; F9
  adds the split button and opens it; the dialog returns the choices
  (ignored paths, start options, defaults) and F9 passes them with the end
  action and programs to startAutoUploader; (b) F6b also builds a minimal
  split button now and F9 extends it; (c) move the start-times dialog
  into F9. Recommendation: (a).
- [x] Q186 (F6) The global row "Für alle nicht eingestellten Pfade". In
  the old app a path counts as "not set" when it is not ignored, not
  private and has no start date (ChooseStartTimesForm.cs); a path whose
  template schedules starts with its start date ticked, so the global
  row reaches it only after the user unticks it; the global row also
  has "Pfad dieses mal nicht überwachen", which the core can only take
  per path. Options: (a) keep the old rule; the UI turns a global
  "ignore" into ignoredThisTime for each path that is "not set" and puts
  the rest into defaultStartOptions; (b) other rules (please give them).
  Recommendation: (a).
- [x] Q187 (F6) The start-times dialog shows the active paths of every
  account (DEC Q47k) or only those of the connected channel (Q163).
  Options: (a) every account's, each row titled with the directory and,
  when more than one account has rows, the channel title; (b) only the
  connected channel's. Recommendation: (a), the run covers all accounts.
- [x] Q188 (F6) German texts. Options: (a) the old texts (W6
  "Veröffentlichung", W9, C5; slot columns Wochentag, "18:00 Uhr", "0 Tage"
  as in TemplateForm.cs:532-538; "Täglich" first in
  the weekday choice), reviewed by the owner in the diff; (b) new texts.
  Recommendation: (a).

## Open questions from F7 (playlists and notifications views)
Found: the core is ready. TemplatePort.update saves addToPlaylist,
playlistId and the notification settings (eight flags, mail receiver);
PlaylistPort has playlists(account) (READ, YouTube's order, cached) and
refreshPlaylists (CHANGE_CONFIGURATION); AccountOverview.mailLogin is the
global mail login (Q97); TemplateEvaluator passes a playlist only when
addToPlaylist is on, and a ticked template without a playlist id adds to
none. The playlist service group stays unbuilt (Q52). Legacy:
TemplateForm.cs:76-101 (mail parts disabled with a hint when mail is not
enabled), :351-360 (a stored playlist that is not in the list silently
selects the first one, so saving changes the target), :1390 (choosing a
playlist sets the id); Designer texts "Nach Upload in Playlist einfügen: ",
"Benachrichtigungen verwalten: ", the four event labels, "Desktop-
Benachrichtigung", "E-Mail-Benachrichtigung", "E-Mail-Empfänger: ".
- [x] Q189 (F7) Split and gate. Options: (a) one step with "Gate: test
  list"; (b) F7a playlists, F7b notifications, each with the gate.
  Recommendation: (a); both are one tab each on the existing window.
- [x] Q190 (F7) Tab "Playlists" (old W6). Options: (a) as in the old app:
  checkbox "Nach Upload in Playlist einfügen:" and a combo of the
  connected channel's cached playlist titles in YouTube's order, enabled
  only while ticked; (b) other layout. Recommendation: (a).
- [x] Q191 (F7) A stored playlist that is not in the cache (deleted on
  YouTube or not refreshed yet). The old app silently selected the first
  playlist, so a save changed the target. Options: (a) an extra first
  entry "Unbekannte Playlist (<id>)" is selected and kept on save until
  the user picks another (deliberate difference); (b) as in the old app.
  Recommendation: (a).
- [x] Q192 (F7) Ticked without a playlist (the cache is empty). Options:
  (a) allowed as in the old app; the upload adds to no playlist (current
  core behavior); the tab shows "Keine Playlists geladen" under the
  combo; (b) saving refuses with a new error. Recommendation: (a).
- [x] Q193 (F7) Refreshing the cache. The old W11 "Playlists verwalten"
  ("Verwalten" > "Playlists", only with a channel: explanation, list Titel,
  Id, Erstelldatum, "Playlists aktualisieren!") is the only place to
  refresh besides the start and the sign-in (Q50). Options: (a) build W11
  in F7 as a modal dialog from "Verwalten" > "Playlists..."; a refresh
  error shows its German text; the template tab reads the cache again
  when the dialog closes or on PLAYLISTS changes; (b) W11 waits for F12.
  Recommendation: (a), the tab's choice depends on it.
- [x] Q194 (F7) Tab "Benachrichtigungen". Options: (a) the old layout:
  group "Benachrichtigungen verwalten:", four event rows ("Neues Video
  gefunden:", "Video-Upload begonnen:", "Video erfolgreich hochgeladen:",
  "Video-Upload mit Fehler abgebrochen:") with "Desktop-Benachrichtigung"
  and "E-Mail-Benachrichtigung", "E-Mail-Empfänger:"; the mail parts are
  disabled while there is no global mail login (Q97), with a new hint
  "Wenn du mit dem Uploader Mails verschicken möchtest, melde dich unter
  Verwalten > Mailversand > Anmelden mit Google an." (the old hint spoke
  of re-linking the account); stored mail flags stay as they are while
  disabled; (b) other layout. Recommendation: (a).
- [x] Q195 (F7) Mail receiver check. Options: (a) none, as in the old app
  (the core sends only to a non-blank receiver); (b) saving refuses mail
  flags without a receiver, or a receiver without "@" (INVALID_TEMPLATE,
  field mailReceiver). Recommendation: (a).
- [x] Q196 (F7) Reuse. analysis/02 proposes the components
  NotificationSettingsEditor and PlaylistTargetEditor, which the
  add-videos and edit-video dialogs (C3) need later. Options: (a) build
  both now as fx:root components with their own small view models (no
  core types in the components) and use them in the template window;
  (b) plain FXML in templates.fxml now, extract later. Recommendation:
  (a).
- [x] Q197 (F7) German texts. Options: (a) the old texts above, the W11
  texts from the old RefreshPlaylistsForm, and the new texts of Q191,
  Q192, Q194, reviewed by the owner in the diff; (b) new texts.
  Recommendation: (a).

## Open questions from F8 (archive and ignore views)
Context: the core has ArchivePort list (pages of 1..500, archive order,
optional account filter), add (skips archived paths), moveBack and delete
by id, and the events ARCHIVE_ENTRY_ADDED / ARCHIVE_ENTRY_REMOVED. An
archive entry has account, path, optional template, archivedAt; no title.
Legacy: MainForm.Designer.cs:885 (tab "Videos, die nicht hochgeladen
werden sollen"), :951/:956 (columns "Video", "Pfad"), :971/:986 and
"In Warteschlange verschieben" (buttons, delete and move back enabled only
with a selection, multi-select, no confirmation), MainForm.resx
archiveLabel.Text (explanation); MainForm.cs:88-100 ("Video" is the job's
title, for a hand-added file the full path), :1097-1117 (file chooser
"Videos zum ignorieren hinzufügen", all files, multi-select).
- [x] Q198 (F8) Scope and gate. The underscore rule and the per-directory
  "ignore path" flag have no view of their own (the flag is in the paths
  dialog, F4), so F8 is the one archive tab. Options: (a) one step, the
  tab "Videos, die nicht hochgeladen werden sollen" in the main window,
  with "Gate: test list"; (b) as (a) without the gate. Recommendation:
  (a).
- [x] Q199 (F8) Column "Video". The old app showed the uploaded video's
  title, or the full path for a hand-added file; archive entries store no
  title (Q24d said titles would come later, they never did). Options:
  (a) the file name (without directory) in "Video", the full path in
  "Pfad" (deliberate difference, no core change); (b) store the title
  on archiving (core, both databases' migrations, export) in a step of
  its own before F8; (c) only one column "Pfad". Recommendation: (a).
- [x] Q200 (F8) Which entries. Options: (a) only the connected channel's
  entries, like the paths tab (Q163); without a channel the tab shows
  the "nicht angemeldet" hint and the buttons are disabled (adding needs
  an account, Q24a); (b) all accounts' entries with a channel column.
  Recommendation: (a).
- [x] Q201 (F8) Large archives (one page holds at most 500). Options:
  (a) the tab reads all pages of 500 one after another and shows the whole
  list, as the old app did; (b) a page control (previous/next).
  Recommendation: (a).
- [x] Q202 (F8) Extra column "Archiviert am" (archivedAt, local time).
  Options: (a) no, as in the old app; (b) yes. Recommendation: (a).
- [x] Q203 (F8) Several selected entries. Delete and move back are one
  port call per entry. Options: (a) as in the old app: no confirmation,
  every selected entry in list order; an entry that fails (for example
  already removed) is skipped, the others go on, and one error message
  lists the German texts of the failures; the list is read again
  afterwards and on archive events; (b) stop at the first failure.
  Recommendation: (a).
- [x] Q204 (F8) German texts. Options: (a) the old texts above plus the
  "nicht angemeldet" hint of the paths tab, reviewed by the owner in the
  diff; (b) new texts. Recommendation: (a).

## Open questions from F9 (run control views)
Context: RunControlPort has startAutoUploader(StartAutoUploader: end
action, programs, start-times choices), startQueue(end action,
programs), stop, finishThenStop (Q47e), cancelEndAction (Q47b),
programs (pid, name, description, sorted by name), startTimes, status
(RunState STOPPED, QUEUE_ONLY, AUTO_UPLOADER, FINISHING; end action;
endActionDueAt); events RUN_STATE_CHANGED, END_ACTION_PENDING. The end
action and programs are taken only at the start (Q47d). Refusals:
NO_ACTIVE_DIRECTORY, END_COMMAND_MISSING, END_SCRIPT_MISSING. The
command line and script of RUN_COMMAND/RUN_SCRIPT (E12b, I2) have no
editor yet. Legacy: MainForm.cs:304-357 (both start buttons; "Abbrechen!"
cancels the AutoUploader and all uploads), :462-515 (button and state
texts per state, start-times menu entry disabled while running),
:816-886 (end action combo; "Programmenden abwarten" enabled only with
an end action, cleared with "Nichts tun"; empty choice unticks it),
:994-1028 (end action after a run that was not cancelled; shutdown via
"shutdown -s -t 60"), :1030-1062 (queue "Start!"/"Abbrechen!", message
box without account); ProcessForm (W10 "Prozesse wählen").
- [x] Q205 (F9) Layout. Options: (a) the old W1 layout in the queue tab:
  group "Automatischer Videoupload" (state text, split button "Sofort
  starten!"/"Abbrechen!" with "Zeiten festlegen und Autouploader
  starten") above the queue; under it the speed limit row, "Am Ende:",
  "Programmenden abwarten" + "[...]", the queue state text and
  "Start!"/"Abbrechen!"; a new view run-control.fxml with its own model,
  included like speed-limit.fxml; (b) other. Recommendation: (a).
- [x] Q206 (F9) Buttons per state. Options: (a) AutoUploader button
  "Sofort starten!" (menu entry enabled) in STOPPED and QUEUE_ONLY,
  "Abbrechen!" (menu disabled) in AUTO_UPLOADER and FINISHING; queue
  button "Start!" only in STOPPED, else "Abbrechen!"; both "Abbrechen!"
  call stop (old CancelAll); starting the AutoUploader while only the
  queue runs is allowed, as in the old app. State texts: the old ones.
  (b) other. Recommendation: (a).
- [x] Q207 (F9) End actions in "Am Ende:". RUN_COMMAND and RUN_SCRIPT
  (E12b) cannot be configured in the UI yet. Options: (a) the old three
  ("Nichts tun", "Programm schließen", "Herunterfahren") now; a new step
  F9b adds "Befehl ausführen" / "Skript ausführen" together with their
  settings (command line, script, close-the-app flags) in the settings
  dialog; (b) all five now plus the settings editor in F9.
  Recommendation: (a).
- [x] Q208 (F9) Changing "Am Ende" or the programs during a run. The old
  app read them only when the run ended, so the user could choose
  "Herunterfahren" after starting; the core takes them only at the start.
  Options: (a) core addition RunControlPort.changeEndAction(caller,
  endAction, programs) while a run is running (CONTROL_QUEUE,
  RUN_STATE_CHANGED, same checks as at the start; refused with
  COMMAND_NOT_ALLOWED when stopped); the UI sends every change during a
  run; still per run, not stored (Q47d); (b) the controls are disabled
  while a run is running (deliberate difference). Recommendation: (a).
- [x] Q209 (F9) A waiting shutdown (60 s, END_ACTION_PENDING). Options:
  (a) under the queue state text: "Der Computer wird um HH:mm:ss
  heruntergefahren." with a button "Herunterfahren abbrechen"
  (cancelEndAction), hidden otherwise; (b) a modal dialog with the same.
  Recommendation: (a).
- [x] Q210 (F9) "Finish then stop" (Q47e, not in the old app). Options:
  (a) the queue button becomes a split button while a run is running,
  menu entry "Nach dem aktuellen Upload beenden"; the queue state text
  in FINISHING is "Die Warteschlange wird nach dem aktuellen Upload
  beendet"; (b) no UI for it now. Recommendation: (a).
- [x] Q211 (F9) Start checks. Options: (a) both start controls disabled
  without a connected channel (old: enabled only with an account); a
  refusal (no active directory, missing end command or script) shows
  its German text in a warning dialog; (b) old message boxes "Kein
  Account verbunden!" instead of disabling. Recommendation: (a).
- [x] Q212 (F9) Dialog "Prozesse wählen" (old W10). Options: (a) as in
  the old app: modal, "Verfügbare Prozesse:", table with a tick, Name,
  Beschreibung (core order), "Aktualisieren", "Bestätigen", "Abbrechen";
  ticking "Programmenden abwarten" opens it, "[...]" opens it again with
  the chosen processes that still run ticked; "Abbrechen" or an empty
  choice unticks the checkbox; "Nichts tun" clears the choice; (b)
  other. Recommendation: (a).
- [x] Q213 (F9) German texts. Options: (a) the old texts plus the new
  ones of Q209 and Q210, reviewed by the owner in the diff; (b) new
  texts. Recommendation: (a).
- [x] Q214 (F9) Split. Options: (a) one step with the test list in
  docs/test-lists/F9.md; (b) F9a buttons and states, F9c end action,
  programs and shutdown. Recommendation: (a).

## Open questions from F10 (manual upload: add-videos dialog)
Context: DEC Q1 replaced the StandardUploader by the add-videos dialog (old
W3) with W4 (template) from the queue "+"; ManualUploadPort (C17, Q56-Q59)
prepares, re-templates, confirms and discards drafts. Missing in the UI:
queue "+" and "x", "Details bearbeiten" (W5) and the details editor C3 that
W3 and W5 share (analysis/02 W3-W5, C3, U11-U14, U22). QueuePort has
editDetails and remove, but no clear.
- [x] Q215 (F10) Split. Options: (a) F10a details editor C3 as an fx:root
  component with its model; F10b W3 + W4 + queue "+"; F10c W5 "Details
  bearbeiten" + queue "x"; each with "Gate: test list"; (b) one step.
  Recommendation: (a).
- [x] Q216 (F10) "x" clears the queue. Options: (a) new core
  QueuePort.clear: removes every entry of the channel, interrupting the
  running one, after the old confirmation "Warteschlange wirklich leeren?";
  (b) the UI removes the entries one by one. Recommendation: (a).
- [x] Q217 (F10) Placement. Options: (a) "+" and "x" in the "Warteschlange"
  group next to start and stop, with tooltips; disabled without a channel;
  "+" prepares for the connected channel; (b) other. Recommendation: (a).
- [x] Q218 (F10) Preparing. Options: (a) prepare runs on the core executor
  while W3 shows "Videos werden vorbereitet ..." and its buttons are
  disabled; missing files are listed in one message; (b) other.
  Recommendation: (a).
- [x] Q219 (F10) Duplicates (Q59). Options: (a) the list entry gets
  "(bereits in der Warteschlange)" or "(bereits hochgeladen)"; nothing is
  blocked; (b) a question before adding. Recommendation: (a).
- [x] Q220 (F10) "Abbrechen" or closing W3 discards the drafts (no cleanup
  script) without asking, as in the old app. Options: (a) yes; (b) ask
  first when drafts exist. Recommendation: (a).
- [x] Q221 (F10) C3 fields. Options: (a) the old C3 fields plus "Speziell
  für Kinder" (B3); notify subscribers, auto levels and stabilize only for
  new uploads (hidden in W5, EditVideoGrid.cs:78, :161, :218); privacy
  wording as in the templates window; tabs "Benachrichtigungen" and
  "Playlists" reuse the F7 components; length counters as in the old app;
  (b) other. Recommendation: (a).
- [x] Q222 (F10) Thumbnail "[...]". Options: (a) file chooser with an image
  filter (jpg, jpeg, png, gif, bmp) and "Alle Dateien"; (b) all files only.
  Recommendation: (a).
- [x] Q223 (F10) German texts. Options: (a) the old W3, W4, W5 and C3 texts
  plus the new ones above, reviewed by the owner in the diff; (b) new texts.
  Recommendation: (a).

## Open questions from F11 (Updater views)
- [x] Q224 (F11) How to show the HTML release notes (J5; old W12 rich text
  with links). Options: (a) JavaFX WebView (new dependency javafx-web,
  about 70 MB in the packaged builds); (b) plain text from the HTML (tags
  removed, paragraphs and list items kept) plus "Im Browser öffnen";
  (c) only the button. Recommendation: (b). Owner: (a).

## Open questions from F12 (remaining windows)
Context: analysis/02 lists W1-W18. Built: W1-W13 (W7 as the planned videos
of the templates window, F5). W14 is the installer helper of E13a (no
window, A9). W15/W16 (playlist service) are design only, W17 (Twitter) is
dropped, W18 (StandardUploader) is replaced by Q1. Left from W1 (U46-U48):
the "Hilfe / Support" links (Q19: none for now), "Logverzeichnis öffnen"
(U47) and the close question while uploading (U48, MainForm.cs:524-540:
"Schließen bestätigen", "Aktuell werden Videos hochgeladen! Das Hochladen
wird abgebrochen und kann beim nächsten Start des Programms fortgesetzt
werden. Möchtest du das Programm wirklich schließen?", Ja/Nein). The app
closes without asking today.
- [x] Q225 (F12) Split (with the owner's request X2). Options: (a) F12a
  "Closing and the help menu" (U47, U48), F12b "One instance", F12c "Keep
  running when the window is closed", each with "Gate: test list"; F12 is
  done with the split; (b) other split. Recommendation: (a).
- [x] Q226 (F12a) Close question, now that closing the window only hides it
  (X2). Options: (a) only "Datei" > "Beenden" (and the tray "Beenden" if
  Q230 says so) while uploads run (RunState QUEUE_ONLY, AUTO_UPLOADER or
  FINISHING) asks the old question; "Nein" keeps the app running; never
  asked for the update hand-over or the end action "Programm schließen";
  (b) never ask. Recommendation: (a).
- [x] Q227 (F12a) "Logverzeichnis öffnen". Options: (a) in "Hilfe /
  Support", opens the "logs" folder in the file manager (UI-local, the
  folder path from the app); (b) leave it out like the other help entries
  (Q19). Recommendation: (a), it is no web link.
- [x] Q228 (F12a) German texts: (a) the old texts above, reviewed by the
  owner in the diff. Recommendation: (a).
- [x] Q229 (F12b) How a new start finds the running app. Options: (a) a
  lock file "instance.lock" in the app data folder (FileChannel.tryLock,
  released by the OS when the process dies) plus a Unix domain socket
  "instance.sock" next to it (Java 16+, also Windows 10+); the new start
  sends "show" and ends with exit code 0; this happens in main() before
  Spring starts; headless run modes refuse to start next to a running app
  with a clear message; (b) a loopback TCP port with a token file.
  Recommendation: (a), only the same user can reach the folder.
- [x] Q230 (F12c) Tray icon. Options: (a) not now: the window comes back by
  starting the app again (and on macOS by clicking the Dock icon); a tray
  icon with "Öffnen"/"Beenden" may follow later; (b) a tray icon now where
  the OS supports it (Windows, macOS; Linux varies). Recommendation: (a).
- [x] Q231 (F12c) Hint when the window is closed while the app goes on.
  Options: (a) the first time only, a desktop notification "Der Uploader
  läuft im Hintergrund weiter. Zum Beenden: Datei > Beenden."; (b) every
  time; (c) never. Recommendation: (a).
- [x] Q232 (F12c) Start hidden. Options: (a) no, every start shows the
  window (a hidden start, for example with the computer's start, may come
  later); (b) a command-line switch --hidden now. Recommendation: (a).

## Open questions from F14 (template recycle bin)
Context: DEC Q168, Q175-Q180 decide the behavior; the core has remove and
removeAll (to the bin) but no list of binned templates, restore or final
deletion yet.
- [x] Q237 (F14) Where. Options: (a) a third list "Papierkorb" in the
  templates window, switched by a toggle "Papierkorb anzeigen" above the
  template list, with "Wiederherstellen" and "Endgültig löschen" (the
  editor is read-only there); (b) a dialog of its own from "Verwalten" >
  "Template-Papierkorb...". Recommendation: (b), the templates window is
  full already.
- [x] Q238 (F14) Final deletion asks first: "Das Template <name> wird
  endgültig gelöscht. Pfade, die es verwenden, nutzen danach das leere
  Standardtemplate. Fortfahren?" (Ja/Nein); "Papierkorb leeren" for all at
  once with the same kind of question. Options: (a) both; (b) only single
  deletion. Recommendation: (a).

## Open questions from F15 (script editor autocompletion, DEC X1)
Context: ScriptArea (RichTextFX CodeArea, F5) edits the preparation and
cleanup scripts; template text fields hold <<< ... >>> code blocks. The
script API has the built-ins ReadFile/FindNumber/RemoveLeadingZeros (and
their lowercase forms) and the constants file, filename, fileext,
filenameext, folder, foldername, template.
- [x] Q233 (F15) Where. Options: (a) in the script editors (preparation,
  cleanup) and in the template text fields while the caret is inside a
  <<< ... >>> block; (b) only the script editors. Recommendation: (a).
- [x] Q234 (F15) What is offered. Options: (a) the built-in functions with
  their parameters, the constants, the template's custom field names,
  Kotlin keywords and the names already used in the same script, filtered
  by the typed prefix (case-insensitive), built-ins first; (b) also members
  after "." for common types (String, List, File). Recommendation: (a), (b)
  later if wanted.
- [x] Q235 (F15) How it opens. Options: (a) Ctrl+Space, and by itself after
  two typed letters; a popup list, Enter or Tab inserts, Esc closes, arrow
  keys move; (b) only Ctrl+Space. Recommendation: (a).
- [x] Q236 (F15) No new dependency: the popup is a ListView in a Popup next
  to the caret of the CodeArea/TextField. Options: (a) yes; (b) look for a
  library. Recommendation: (a).

## Open questions from F13 (English as the second language, DEC X3)
Context: German texts live in five bundles: UI messages (455 keys),
desktop notifications (8), mails (28), YouTube (2), persistence (8). The
language is one bean UiLanguage("de") (Q137); the YouTube category and
language names and the release notes (release-notes-<lang>.html) already
take a language tag. A change of language needs a restart (Q137).
- [x] Q239 (F13) Split. Options: (a) F13a "English translation" (all five
  bundles in English, the checks extended), then F13 "Language selection",
  each with "Gate: test list"; (b) one step. Recommendation: (a).
- [x] Q240 (F13a) Who writes the English texts. Options: (a) Opus
  translates every key, keeping names like "AutoUploader" and
  "STFU"; the owner reviews them in the diff; (b) the owner writes them.
  Recommendation: (a).
- [x] Q241 (F13) Language at the first start (nothing stored yet). Options:
  (a) German when the system language is German, else English; (b) always
  German. Recommendation: (a).
- [x] Q242 (F13) Where it is chosen. Options: (a) settings dialog group
  "Sprache" with a choice "Deutsch" / "English" (each name in its own
  language), stored with the other settings (new setting, both databases,
  export); after "Speichern" with a new language the hint "Die Sprache wird
  beim nächsten Start übernommen." in the new language; (b) a menu entry.
  Recommendation: (a).
- [x] Q243 (F13) What follows the language. Options: (a) everything with
  texts: the UI, desktop notifications, mails, the YouTube category and
  language names, the release notes (English notes, German when there are
  none); logs stay English; (b) only the UI. Recommendation: (a).
- [x] Q244 (F13a) Bundle files and checks. Options: (a) messages_en,
  desktop_en, mail_en, youtube_en, persistence_en next to the German base
  files; the i18n quality checks require the same keys and placeholders in
  both languages; the pseudo-locale check stays; (b) other. Recommendation:
  (a).
- [x] Q245 (F13a) English release notes: release-notes-en.html is written
  by the owner like the German one (E13a); until then English users see the
  German notes. Options: (a) yes; (b) Opus writes a first English version.
  Recommendation: (a).

## F16 Live language change (owner request 2026-12-18, DEC X5)
- [x] Q246 (F16) What switches live. Options: (a) everything that follows the
  language today (Q243): the UI, desktop notifications, mails, the sign-in
  page, release and update notes, YouTube category and language names; logs
  stay English; (b) only the UI, the rest after a restart. Recommendation: (a).
- [x] Q247 (F16) How the UI switches. Options: (a) after "Speichern" the main
  view is built again in the same window with the new texts; the queue, the
  run state and running uploads live in the core and stay as they are; the
  selected account and tab stay; the window title changes; the open release
  notes or update window (the only non-modal ones) closes and can be opened
  again from "Hilfe"; (b) the app restarts itself. Recommendation: (a).
- [x] Q248 (F16) When it may switch. Options: (a) any time, also while
  uploads run (they are not touched); (b) only when nothing runs.
  Recommendation: (a).
- [x] Q249 (F16) Confirmation. Options: (a) none: "Speichern" applies it and
  the restart hint (Q242) is dropped; (b) a question "Sprache jetzt
  umstellen?". Recommendation: (a).
- [x] Q250 (F16) YouTube category and language names are stored per language.
  Options: (a) after a switch they behave like an account without names in
  that language today (the stored ones if there, else loaded the way they
  are loaded today); (b) loaded again at once for every account.
  Recommendation: (a).

## F17 Upload and queue fixes (owner review 2026-12-19, DEC X6)
- [x] Q251 (F17) Progress at least once per second. Today the progress comes
  only with each confirmed 10 MB chunk (about every 5 s). Options: (a) the
  YouTube adapter reports the bytes sent within a chunk, at most every
  500 ms; the resume point stays per confirmed chunk; (b) smaller chunks
  (1 MB), which means many more requests. Recommendation: (a).
- [x] Q252 (F17) Resume data. Today each confirmed chunk saves the resume data
  into the queue entry, which raises its version, so any edit during an
  upload fails with a version conflict. Options: (a) a table of its own
  (upload_resume: entry, handle, confirmed bytes, size, file time, saved
  at), both databases, the migration moves existing data; saving it never
  touches the entry's version; still never exported (Q80); (b) same table,
  saved without a new version. Recommendation: (a), as the owner suggested.
- [x] Q253 (F17) A successful upload leaves the queue at once today (SC7,
  Q22h). Options: (a) it stays in the queue as "Erfolgreich" and goes into
  the archive at once as well (duplicate protection as today); "x" or
  clearing removes it from the queue, the archive entry stays; (b) it stays
  and goes into the archive only when removed. Recommendation: (a).
- [x] Q254 (F17) Editing a successful upload. Options: (a) saving changed
  details reopens only the affected steps (as for a running upload, Q33b)
  and the entry waits again; the upload routine sends the changes (details,
  thumbnail, playlist), never the video again, then it is successful
  again; (b) other. Recommendation: (a).
- [x] Q255 (F17) Categories and languages. Today they load only at sign-in,
  so a failure there leaves them empty. Options: (a) at every start, in the
  background, for each signed-in channel (two cheap YouTube calls each);
  a failure keeps the stored ones and is logged; (b) only when empty.
  Recommendation: (a), as the owner suggested.

## F18 UI revamp (owner review 2026-12-19, DEC X6)
- [x] Q256 (F18) Distances. Options: (a) one stylesheet for all views: every
  window, dialog and tab content gets the old app's distance to the edges,
  and forms use grids with fixed row and column gaps (values read from the
  old XAML, documented in docs/analysis); (b) per view. Recommendation: (a).
- [x] Q257 (F18) Run controls. Options: (a) queue: only "Starten" or only
  "Stoppen"; AutoUploader: while it runs only "Stoppen" ("Starten" and
  "Erweitert" hidden), while it is stopped only "Starten" and "Erweitert"
  ("Stoppen" hidden); the combined button stays as it is; (b) other.
  Recommendation: (a).
- [x] Q258 (F18) Templates window. Options: (a) the toolbar buttons (new,
  delete, ...) get one width, the widest; the tab content gets a border
  and inner distance; expert mode shows the variables in a table (name,
  meaning) and the system functions in a read-only Kotlin editor with
  highlighting, each explained by comments above its signature; (b) other.
  Recommendation: (a).
- [x] Q259 (F18) Settings dialog. Options: (a) distance to the edges as
  everywhere (Q256), the "Templates" checkbox and the language choice
  left-aligned like the other groups; (b) other. Recommendation: (a).

## New phases (owner request 2026-12-19, DEC X7); answered when the phase starts
- [x] Q260 (KB1) Kind of shortcuts (rewritten 2026-12-26 after the owner's idea).
  The idea: the later console view (CLI phase) looks as close to the JavaFX
  windows as a character grid allows (boxes, buttons, lists, tables, tabs,
  dialogs; no thumbnails), and it is used in three ways at once:
  - a cursor (the focus) moved with the arrow keys, Tab, Enter and Esc;
  - the mouse: terminals report clicks, scrolling and dragging per character
    cell (Windows Terminal, macOS Terminal, iTerm2, GNOME Terminal, Konsole,
    also over SSH);
  - Ctrl+letter shortcuts for quick commands, like nano.
  A full-screen terminal program runs in raw mode, so Ctrl+C, Ctrl+Z, Ctrl+S
  and Ctrl+Q reach it too (the first version of this question said the
  terminal takes them; that was wrong). Not usable as shortcuts:
  - Ctrl+I, Ctrl+M, Ctrl+H, Ctrl+[: a terminal sends them as Tab, Enter,
    Backspace and Esc;
  - Ctrl+Shift+letter: not told apart from Ctrl+letter; Ctrl+digit: mostly
    not delivered; Ctrl+Shift+C/V: kept by many terminals;
  - Ctrl+A, C, V, X, Z, Y: text editing, in both views.
  That leaves about 15 letters per window, enough with a shortcut bar.
  Options:
  (a) single letters and F-keys like a TUI (the first recommendation);
  (b) Ctrl combinations for the desktop only, without thinking of the console;
  (c) one list of commands, each with a Ctrl+letter shortcut that is the same
      in the JavaFX windows and in the later console view, without the keys
      above; moving around by arrow keys, Tab, Enter, Esc and the mouse; a
      shortcut bar like nano's (for example "^S Start") where a window has
      room. KB1 writes only this table; the console view itself (cursor,
      mouse, the layout of each window, a library such as JLine 3 or
      Lanterna) is designed in the CLI phase, as a UI adapter of its own
      next to JavaFX that uses the same commands.
  Recommendation: (c). Answered (c), owner 2026-12-26.
- [x] Q261 (KB1) Text fields take letters. Options: (a) single-letter keys
  act only when no text field has the focus; Esc leaves a text field;
  (b) other. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q262 (KB2) The menu. Options: (a) every menu entry shows its shortcut
  and the menu bar gets F10 / Alt as usual; the menu is regrouped by task
  (Uploads, Templates, Channel, Settings, Help) in the concept of KB1;
  (b) only shortcuts, the menu stays. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q263 (KB4) "Taskbar entry": a tray icon (answered, DEC X8).
- [x] Q271 (KB4) Telling whether a tray icon can be seen. Java only says
  whether the desktop supports a tray (SystemTray.isSupported); some
  desktops (GNOME without an AppIndicator extension) report support but show
  nothing. Options: (a) trust isSupported, plus a setting "Kein Tray-Symbol
  sichtbar" the user can tick, which makes closing the window ask as below;
  (b) only isSupported. Recommendation: (a); KB4 checks first whether a
  better test exists on Linux (for example the StatusNotifierWatcher on
  D-Bus).
- [x] Q264 (YT1, see also YT5; answered: DEC "Answers after CS7": (b) SMTP) Mail notifications use gmail.send, a restricted scope:
  verification then needs a yearly paid security assessment. Options:
  (a) keep Gmail and do the assessment; (b) send the mails over SMTP with
  the user's own mail server instead and drop the scope; (c) drop mail
  notifications. Recommendation: decide after YT1 shows the cost; (b) is
  the likely way.
- [x] Q265 (YT2) Domain. Google needs a domain the owner verifies. Options:
  (a) <user>.github.io (verifiable through Search Console); (b) an own
  domain pointing to GitHub Pages. Recommendation: (b) if you have one,
  else (a).
- [x] Q266 (YT4) The client secret of a desktop app is not secret (Google
  says so for installed apps). Options: (a) shipped in the release build
  from a CI secret, never in the repository; self-built copies use their
  own client; (b) other. Recommendation: (a).
- [x] Q267 (LR1) Hosting. GitHub can do it: a signed apt repository and an
  rpm repository are static files, so GitHub Pages (or a branch served by
  Pages) can host both, with the packages either in Pages (limit about
  1 GB per site, 100 MB per file) or downloaded from the GitHub release.
  Options: (a) GitHub Pages; (b) your server (aptly or reprepro for apt,
  createrepo_c for rpm, any web server); (c) the openSUSE Build Service,
  which builds and hosts apt and zypper repositories for free.
  Recommendation: (a), because it needs no server and CI can publish it;
  (b) if the files outgrow Pages.
- [x] Q268 (LR1) Package formats. Options: (a) .deb (Debian, Ubuntu) and
  .rpm (openSUSE, Fedora); (b) also Flatpak or AppImage. Recommendation: (a).
- [x] Q269 (LR3) How the app knows it came from a package. Options: (a) the
  package build writes a marker into the installed files (for example
  install-source=package next to the JAR); (b) the app asks dpkg or rpm.
  Recommendation: (a).
- [x] Q270 (H2) Checking the comments. Options: (a) detekt with its rule for
  undocumented public functions and classes in the build (a new dependency);
  (b) an own architecture-style test that reads the sources. Recommendation:
  (a); Dokka can then make HTML from the same comments.

## PS Playlist service (owner request 2026-12-21, docs/analysis/15-playlistservice-old.md)
Owner's frame: a program of its own (not part of stfu-ok, each starts
without the other), one instance, runs in the background, may run 24/7 on
any machine suitable to run a service (Windows, macOS, Linux, a home
server, a vServer on the internet; DEC X9, a Pi is only one example);
stfu-ok gets a menu entry that opens the playlist service's main window.
Answers: DEC "Answers in PS1". The step numbers
PS2-PS9 refer to the draft split in Q301.
- [x] Q272 (PS7) Where the main window runs. A server often has no screen, so
  the window has to reach the service over the network anyway. Options:
  (a) the window is a client of the service's API in every case; it lives in
  a module both programs use: the playlist service shows it in desktop mode,
  and stfu-ok's menu entry opens the same window inside stfu-ok, connected to
  the configured service (local or on another machine); (b) the menu entry starts (or
  brings to the front) the separate playlist service program on this PC,
  which then connects to the configured service; (c) a web page served by
  the service, the menu entry opens the browser. Recommendation: (a): one
  window, works locally and remotely, stfu-ok starts no second program.
- [x] Q273 (PS5) Run modes of the playlist service. Options: (a) "headless"
  (no window, no tray, no JavaFX; for servers, started by the OS or by hand)
  and "desktop" (service plus window and tray icon; closing the window keeps
  it running like stfu-ok, DEC X8); chosen by a start argument, headless
  also when no display exists; (b) headless only, the window exists only in
  stfu-ok. Recommendation: (a). Owner 2026-12-21: rather always an OS
  service (systemd or an alternative), the window in stfu-ok and a small
  separate program for the desktop use; asked again in Q302-Q309.
- [x] Q274 (PS5) One instance. Options: (a) like stfu-ok (Z2): one running
  service per instance folder; a second start brings the window to the
  front (desktop) or ends with a message (headless); its own default
  instance folder, never stfu-ok's; a taken port gives a clear error;
  (b) other. Recommendation: (a).
- [x] Q275 (PS5) Protocol between window/stfu-ok and the service. Options:
  (a) HTTP with JSON like the old service, but a new versioned API
  (/api/v1/...), not compatible with the old C# client; (b) the old API
  unchanged; (c) gRPC. Recommendation: (a).
  Owner 2026-12-21 asked what gRPC is and whether it is safer or better.
  Explained in the session: gRPC is a call framework from Google on HTTP/2
  with a binary format (Protocol Buffers) and code generated from .proto
  files. Not safer: both are as safe as their TLS (Q277). Better only for
  high volume or streaming, which this service does not need; it costs
  more dependencies, code generation in the build, and no curl or browser
  access, and the later web frontend (spec/09) would need a proxy
  (gRPC-Web). Still open: (a) or (c).
- [x] Q276 (PS5) HTTP server library, a new dependency used only by the
  service's app module (the core stays free of it; the client side uses the
  JDK's java.net.http, no new dependency). Options: (a) Spring Boot web
  (spring-boot-starter-web, embedded Tomcat), same stack as today, runs on
  small machines too; (b) Ktor server; (c) the JDK's built-in HttpServer, no
  dependency but more hand work (routing, JSON errors). Recommendation: (a).
- [x] Q277 (PS5) Transport security. The service holds the YouTube refresh
  tokens of the linked channels. Options: (a) HTTPS with a self-signed
  certificate the service creates on its first start; on the first
  connection the client shows the fingerprint and remembers it (trust on
  first use), a changed certificate is refused with a warning; (b) plain
  HTTP like the old service, LAN only; Recommendation: (a), because the
  access key (Q278) would otherwise travel in clear text.
- [x] Q278 (PS5) Who may use the service. Options: (a) the service creates a
  random access key on its first start and writes it to a file in its
  instance folder (owner-readable only, never logged); the user copies it
  into stfu-ok's settings (stored in the credential store, DEC Q11); the
  service can create a new key; (b) user name and password in the service's
  settings, basic auth like the old service. Listening: headless on all
  interfaces, desktop mode on localhost only unless "im Netzwerk erreichbar"
  is ticked. Recommendation: (a).
- [x] Q279 (PS4) How the service gets YouTube access without receiving the
  client secret (ADD 6). Options: (a) the user signs in from the window on
  the desktop (browser, loopback redirect, PKCE, as stfu-ok does); the
  window sends only the authorization code, the PKCE verifier and the
  redirect URI to the service, which redeems them with its OWN copy of the
  app's OAuth client (built in like in stfu-ok, Q266) and keeps the tokens;
  (b) Google's device flow ("go to google.com/device and enter ABCD-EFGH"),
  shown in the window or the headless console; needs a second OAuth client
  of the type "TVs and limited input devices" and its own verification;
  (c) stfu-ok hands its refresh token to the service. Recommendation: (a);
  nothing secret travels, and it works for every machine without a
  browser because the browser runs on the desktop.
- [x] Q280 (PS4) Google permission of the service. Options: (a) only the
  "youtube" scope (needed to read the status of private videos and to add
  to playlists), no upload and no Gmail; (b) other. This adds the service's
  sign-in to what phase YT has to get verified. Recommendation: (a).
- [x] Q281 (PS8) Which service account a template uses. The old template
  chose a service account by id. Options: (a) automatically the service
  account with the same channel id as the template's stfu-ok account; the
  template field playlistServiceAccountId is dropped; a channel that is not
  linked in the service makes the step fail with a clear message; (b) chosen
  per template as before. Recommendation: (a).
- [x] Q282 (PS2) When a video counts as published. The old service adds when
  the video is not private, OR has no publishAt, OR publishAt has passed
  (analysis/15 6.5), so a private video without a schedule is added at
  once. "Whenever it goes public" includes videos you publish by hand later.
  Options: (a) add only when the privacy status is "public"; a scheduled
  video is checked again at publishAt + 10 s, any other private or unlisted
  video every 30 minutes; after 30 days without publication the task is
  Failed ("nicht veröffentlicht"); (b) as the old service; (c) public or
  unlisted counts. Recommendation: (a) (each check costs 1 quota unit).
- [x] Q283 (PS2) Errors and retries. Old: 13 attempts 5 minutes apart for
  every failed add, missing video or playlist fails at once, network errors
  fail at once or leave the task stuck (analysis/15 6.6-6.8). Options:
  (a) temporary errors (network, HTTP 5xx) are retried after 1, 5, 15, 60
  minutes and then hourly for at most 7 days; quota exceeded waits for the
  quota reset (midnight America/Los_Angeles plus a random delay, as in
  stfu-ok); permanent errors (video or playlist gone, 403 forbidden) fail at
  once; a revoked sign-in marks the channel "Anmeldung erforderlich" and its
  tasks wait until it is signed in again; (b) as the old service.
  Recommendation: (a).
- [x] Q284 (PS2) Video already in the playlist. The old service adds it
  again (YouTube allows duplicates). Options: (a) check first (1 quota
  unit); if it is there the task is Done; (b) as the old service.
  Recommendation: (a).
- [x] Q285 (PS7) Finished tasks. Options: (a) as the old service: Done and
  Failed tasks stay until the user deletes them (single, or all of a
  channel); (b) deleted automatically after a time. Recommendation: (a).
- [x] Q286 (PS2) Trying a failed task again. Old: saving an edited task sets
  it Open but keeps the attempt count. Options: (a) "Erneut versuchen" and
  saving an edited task set it Open and reset the attempts; (b) as the old
  service. Recommendation: (a).
- [x] Q287 (PS7) Contents of the main window (old W15/W16, analysis/07 3.3).
  Options: (a) a status line (connected service, version, connection
  state); tab "Kanäle": linked channels, link (sign-in, Q279), unlink;
  tab "Aufgaben": filters (channel, state, text in video or playlist title,
  time range), a table (video, playlist, time, state, attempts, last
  error), new / edit / delete / try again; in the task dialog the video as
  link or id and the playlist chosen from the channel's playlists (loaded
  through the service) or entered as link or id; the service's own
  settings (port, network access, new access key, log level) only in
  desktop mode on the same PC; (b) only the old functions without the
  playlist selection and the last error. Recommendation: (a).
- [x] Q288 (PS8) The upload step in stfu-ok (PLAYLIST_SERVICE, today always
  skipped). The old template had a direct playlist add and, separately,
  "send to the playlist service". Options: (a) per template one playlist and
  a choice "direkt nach dem Upload" or "über den Playlistservice, sobald das
  Video öffentlich ist"; the service step creates the task (time = publishAt
  if scheduled, else now), keeps the task id with the queue entry, and a
  later change of playlist or publication time updates the task (the Q254
  rule reopens the step); an unreachable service makes the step fail and
  retry like every other step; (b) both independently as in the old app.
  Recommendation: (a).
- [x] Q289 (PS7) Settings in stfu-ok. Options: (a) a group "Playlistservice"
  in the settings dialog: use it (on/off), address (host and port, default
  localhost:10800), access key (credential store), remembered certificate
  (Q277, with "vergessen"), "Verbindung testen"; the menu entry is always
  there and the window says "nicht eingerichtet" with a button to the
  settings when it is off; (b) other. Recommendation: (a).
- [x] Q290 (PS3) Database of the service. Options: (a) its own database,
  SQLite in its instance folder by default, PostgreSQL optional, Flyway
  with one folder per vendor (the fixed decisions of stfu-ok); (b) SQLite
  only. Recommendation: (a).
- [x] Q291 (PS3) Where the service keeps the YouTube tokens. The spec puts
  tokens in the OS credential store, but a headless Linux server usually
  has none (Secret Service needs a desktop session). Options: (a) the credential
  store where one is available, else a token file readable only by the
  service's user, documented as such; (b) always that file; (c) the file
  encrypted with a password entered at every start (no unattended restart).
  Recommendation: (a).
- [x] Q292 (PS2) Code organisation. Options: (a) same repository and Maven
  build, new modules: a playlist service core (rules and ports, no
  framework), a shared API module (JSON types and the HTTP client used by
  stfu-ok and the window), the service app (Spring Boot, HTTP server,
  scheduler, persistence, YouTube); the window as an FXML component in a
  module both programs use; YouTube and persistence code shared with the
  existing adapters where it fits; architecture tests cover the new
  modules; (b) a separate repository. Recommendation: (a).
- [x] Q293 (PS9) Delivery on any machine (X9). Options: (a) a second JAR
  (stfu-ok-playlistservice.jar, Q298) in the same release and in every desktop package
  with its own start entry; for servers the plain JAR plus service files
  and a short guide (needs Java 25); later .deb/.rpm for amd64 and arm64
  in phase LR; (b) a native arm64 image built in CI (needs an ARM runner).
  Recommendation: (a).
- [x] Q294 (PS9) Updates of the service. The old service updated itself
  unattended (daily at 04:xx, from Google Drive, no verification).
  Options: (a) desktop mode uses the same Automatic Update as stfu-ok;
  headless only reports a new version (log and window), installing goes
  through the package manager (LR) or by hand; (b) headless also installs
  unattended at night and restarts (needs systemd to restart it); (c) no
  updates for the service. Recommendation: (a).
- [x] Q295 (PS5) Versions. Options: (a) same version number and same GitHub
  release as stfu-ok; the client checks the API version and shows
  "Version des Playlistservice passt nicht" when they do not fit; (b)
  versioned on its own. Recommendation: (a).
- [x] Q296 (PS3) Data of the old service (Derby, ./data). Options: (a) no
  import: its tokens belong to the old OAuth client and its tasks are past;
  (b) import accounts and open tasks. Recommendation: (a).
- [x] Q297 (PS2) Telling the user about failed tasks. The old service only
  logged. Options: (a) as before: the window shows failed tasks, nothing
  else; (b) a desktop notification in desktop mode; (c) mail (depends on
  YT5). Recommendation: (a) for now.
- [x] Q298 (PS7) Name. Options: (a) "STFU Playlistservice" in texts,
  playlistservice.jar, instance folder "stfu-playlistservice" next to
  stfu-ok's; (b) other. Recommendation: (a).
- [x] Q299 (PS1) Rules for legacy-playlistservice/. CLAUDE.md names only
  legacy-csharp/. Options: (a) the same rules apply (read-only, ignored,
  never copy code, never print secrets); you add that to CLAUDE.md or allow
  me to. Note: utils/ServiceUpdater.java:28 still holds a Google API key
  (also in the built JARs under target/); please revoke it in the Google
  Cloud console. Recommendation: (a).
- [x] Q300 (PS5) Timing. The old service starts one thread per task. Options:
  (a) one scheduler with an injected clock that wakes for the next due
  task; on start every open task that is due runs at once (also tasks that
  became due while the service was off); (b) other. Recommendation: (a).
- [x] Q301 (PS1) Draft split, final after the answers, each with Gate: test
  list: PS2 core (task model, publication rule, retries, quota wait,
  duplicates; fakes, characterization tests from analysis/15); PS3
  persistence (schema, accounts, tasks, token storage); PS4 YouTube adapter
  (video status, playlists, add, duplicate check, code exchange, refresh);
  PS5 service app (run modes, one instance, API, security, scheduler);
  PS6 client (HTTP client adapter, contract tests against the real
  server); PS7 window and stfu-ok menu entry and settings; PS8 stfu-ok
  upload step and template option; PS9 delivery, systemd unit, updates.
  Options: (a) as drafted; (b) other. Recommendation: (a).
### Follow-ups (owner answers 2026-12-21, Q273 and X9: any machine)
- [x] Q302 (PS5) Shape of the programs (Q273, owner's proposal). Options:
  (a) three parts: 1. the service stfu-ok-playlistservice, always headless
  (no window, no tray, no JavaFX), the same program on every machine, kept
  running by whatever the machine uses (Q304); 2. the window as a client
  component that stfu-ok's menu entry opens inside stfu-ok; 3. a small
  desktop program "STFU-OK Playlistservice" that shows the same window
  without stfu-ok and controls a service on this computer (state, start,
  stop, set up or remove the user service, open the log folder); the
  service never needs it to run; (b) parts 1 and 2 only, the control
  functions sit in stfu-ok's window when the service runs on the same
  computer; (c) Q273 (a), one program with a headless and a desktop mode.
  Recommendation: (a): the service stays small and identical everywhere,
  every UI is only a client, and people without stfu-ok still get a window.
- [x] Q303 (PS7) Who shows the desktop notification of a failed task (Q297
  (b)); the service has no desktop. Options: (a) the control program of
  Q302, which can stay in the tray and start with the login (setting);
  (b) the control program and stfu-ok while it runs and is connected (a
  failure may then appear twice); (c) only stfu-ok. Recommendation: (a).
- [x] Q304 (PS9) Running as a service on each OS (X9). Facts: a Java program
  cannot be a Windows service on its own, and not every Linux has systemd.
  Linux with systemd: user service (no root; runs without a login only with
  "loginctl enable-linger", which may ask for an admin password) or system
  service (root). Linux without systemd: OpenRC (Alpine, Gentoo), runit
  (Void), s6, dinit (Artix, Chimera), SysV init (Devuan, Slackware), with no
  common user-service idea. FreeBSD: rc.d. macOS: LaunchAgent (per user,
  while logged in) or LaunchDaemon (root, from boot). Windows: a Task
  Scheduler task at log-on (per user, no admin, while logged in) or a real
  Windows service through a wrapper such as WinSW (new dependency, admin).
  Containers (Docker, Podman): the runtime restarts the program, no init
  system inside. Options: (a) the service never puts itself in the
  background, it runs in the foreground and the OS keeps it running;
  automatic setup (Q293, Q306) for systemd user services (with the lingering
  offer), macOS LaunchAgents and the Windows Task Scheduler; for everything
  else (system services, OpenRC, runit, s6, dinit, SysV, rc.d, WinSW,
  containers) the guide gives ready-to-copy files and commands; (b) also
  automatic system-service setup when started with admin rights; (c) systemd
  only. Recommendation: (a).
- [x] Q305 (PS9) Container image for servers. Options: (a) a Dockerfile and a
  guide in the repository, everyone builds the image; (b) an image for amd64
  and arm64 published with every release in the GitHub Container Registry;
  (c) none. Recommendation: (a) now, (b) as a later step if wanted.
- [x] Q306 (PS5) The question "als Benutzerdienst einrichten?" (Q293) when the
  service has no window. Options: (a) asked where the user is: in the
  terminal when the service was started by hand in a terminal and no user
  service exists for this instance ("[j]a / [n]ein / [N]icht mehr fragen");
  never without a terminal or when a service manager started it; also by the
  control program and stfu-ok's window when they connect to a service on the
  same computer that is not set up; "Nicht mehr fragen" is stored in the
  service's settings and holds for all three; (b) only in the terminal;
  (c) only in the control program. Recommendation: (a).
- [x] Q307 (PS5) Certificates for a service on the internet (X9, Q277).
  Options: (a) the client accepts a certificate its system trusts (for
  example Let's Encrypt, directly or behind a reverse proxy such as nginx or
  Caddy); the service can load a given certificate (PEM files or a keystore
  in its settings); only otherwise its self-signed certificate with trust on
  first use (Q277); (b) only the self-signed certificate.
  Recommendation: (a).
- [x] Q308 (PS5) Listening address (replaces the desktop-mode part of Q278).
  Options: (a) only this computer (localhost) by default; the first-start
  question, the control program and the guide offer "von anderen Computern
  erreichbar" (all interfaces, protected by TLS and the access key; the OS
  firewall may ask); (b) all interfaces by default. Recommendation: (a).
- [x] Q309 (PS5) Settings of a service without a window (replaces the
  desktop-mode part of Q287). Options: (a) a settings file in the instance
  folder, overridable by start arguments and environment variables (usual
  for services and containers); what is needed at start (address, port,
  database, certificate) only there; the rest (log level, new access key,
  "Nicht mehr fragen") also from the window through the API with the access
  key; the control program on the same computer may edit the file and
  restart the service; (b) only the file, edited by hand.
  Recommendation: (a).
### Follow-ups to Q304 (owner 2026-12-21: user chooses user or system service, admin prompt for a system service)
- [x] Q310 (PS9) Admin prompt and system service per OS. Options: (a) Linux
  with systemd: pkexec (the desktop's polkit password dialog; in a terminal,
  for example over SSH, it asks there, else sudo), unit in
  /etc/systemd/system; macOS: the system's password dialog (osascript "with
  administrator privileges"), LaunchDaemon in /Library/LaunchDaemons;
  Windows: the UAC prompt, the system service is a Task Scheduler task "at
  system start" that runs without a login and restarts after a failure (no
  new dependency); (b) as (a), but Windows gets a real Windows service
  through the WinSW wrapper (new dependency, shows in services.msc). In both
  cases Linux without systemd, FreeBSD and containers keep the guide of
  Q304; the control program can switch between user and system service and
  remove it, and changing or removing a system service asks for admin
  rights again. Recommendation: (a).
- [x] Q311 (PS9) Which account runs a system service. Options: (a) the user
  who set it up: same instance folder, settings and tokens as a user
  service, so switching needs no move; where that account's credential
  store cannot be reached without a login (Windows tasks without a stored
  password, Linux without a session) the token file of Q291 is used;
  (b) a dedicated account "stfu-ok-playlistservice" created during setup,
  data in the system's folder for services (/var/lib, C:\ProgramData,
  /Library/Application Support): more isolated and usual on servers, but
  setup creates an OS account, switching moves the data, and editing its
  settings file needs admin rights. Recommendation: (a), (b) described in
  the guide for servers.

## Open questions from PS7c (answered by the owner 2026-12-25)
- [x] Q312 (PS7c) Size. The step holds: a new program (start, one instance, window), finding the local service,
  its state, start and stop, the log folder, tray and background (X8), failed-task notifications (Q303) and start
  with the login. Options: (a) split: PS7c1 program, one instance, window on the local service, state, log folder;
  PS7c2 tray and background, failed-task notifications, start with the login, start and stop; (b) one step.
  Recommendation: (a).
- [x] Q313 (PS7c) stfu-ok's desktop parts. The control program needs what stfu-ok already has: one instance
  (InstanceLock, InstanceChannel, "show" request), the Swing host window with JavaFX, tray and desktop
  notifications (tray on Windows/macOS, D-Bus on Linux), opening a folder. The architecture rule forbids the
  playlist service packages to use stfu-ok's code. Options: (a) move these parts without stfu-ok types into small
  shared modules (like stfu-os-secrets and stfu-oauth-loopback, for example stfu-desktop-instance and
  stfu-desktop-notifications), stfu-ok wraps them as before; (b) copy them into the control program.
  Recommendation: (a), one copy of OS-specific code.
- [x] Q314 (PS7c) Which service the program shows. Options: (a) the service on this computer, read from its
  instance folder (default folder or a chosen one): port and listening address from playlistservice.properties,
  the key from access-key, the certificate fingerprint from tls/ (so no trust question; same user, Q311); a port
  given only by start argument or environment variable is not seen; (b) like stfu-ok: address, key and
  certificate entered by the user, any service; (c) (a) by default plus (b) as "anderer Dienst".
  Recommendation: (a); (c) only if you want the program for remote services too.
- [x] Q315 (PS7c) Start and stop before PS9 (no OS service yet). Options: (a) "Starten" runs the service JAR as a
  separate process with the same Java (it keeps running when the control program ends); "Stoppen" asks the
  service to end through a new API call POST /api/v1/stop (with the key; an addition, API version stays 1); PS9
  then uses systemctl, launchctl or the Task Scheduler for a set-up service; (b) PS7c only shows the state, start
  and stop come with PS9. Recommendation: (a).
- [x] Q316 (PS7c) Where the service JAR is (for "Starten", Q315 a). Packaging comes in G/PS10. Options: (a) next
  to the control program's JAR under its release name, overridable by a setting; until packaging the setting
  names the built JAR; (b) only a setting. Recommendation: (a).
- [x] Q317 (PS7c) The program's own data. Options: (a) its own folder "stfu-ok-playlistservice-control" in the
  application data: control.properties (instance folder, start with the login, notifications on/off, language),
  the state of the notifications, logs/; (b) inside the service's instance folder. Recommendation: (a), the
  service stays untouched by its clients.
- [x] Q318 (PS7c) Failed-task notifications (Q303 a). Options: (a) while the program runs (also in the tray) it
  asks the service every 60 s for tasks that failed since the last check (GET /tasks?state=FAILED&changedAfter=);
  one notification per task (video, playlist, error text), at most 5 at once, then one "und N weitere"; the time
  of the last check is stored, so a restart does not repeat old ones; (b) only a count in the tray tooltip.
  Recommendation: (a).
- [x] Q319 (PS7c) Start with the login (setting, off by default). Options: (a) now, per OS: Linux an XDG autostart
  file (~/.config/autostart), macOS a LaunchAgent (RunAtLoad), Windows a shortcut in the user's Startup folder;
  the command is the running Java with the program's JAR, the packages (G) replace it with their launcher;
  (b) the setting waits for the packages (G). Recommendation: (a).
- [x] Q320 (PS7c) Language of the program. Options: (a) like stfu-ok: a stored choice (German, English) in its
  settings, else German on a German system, else English, switched live; (b) only the system language.
  Recommendation: (a).

## Open questions from PS8-PS10 (answered by the owner 2026-12-25)
- [x] Q321 (PS8) The route of the playlist. Options: (a) chosen in the template ("direkt nach dem Upload" or "über den
  Playlistservice, sobald das Video öffentlich ist") and taken by each queue entry, whose editor shows the same choice;
  (b) only in the template. Recommendation: (a), the entry editor already shows the playlist.
- [x] Q322 (PS8) Playlist changed after the service already added the video (task done). Options: (a) a new task for
  the new playlist; the old playlist keeps the video, as the direct step does today; a changed time alone then does
  nothing; (b) the change is refused. Recommendation: (a).
- [x] Q323 (PS8) Route switched to "direkt" or playlist removed while the task is still open. Options: (a) the open
  task is deleted in the service; (b) it stays. Recommendation: (a).
- [x] Q324 (PS9) Size. PS9 holds the user service and the system service on three systems, the question in three
  places, switching, removing, and start/stop through the service manager. Options: (a) split: PS9a user service,
  the question (terminal, control program, stfu-ok), start/stop through the manager; PS9b system service with the
  admin prompt, switching and removing; both done today one after another; (b) one step. Recommendation: (a).
- [x] Q325 (PS9) Where the setup code lives. Options: (a) a new module stfu-ok-playlistservice-setup (no Spring, no
  UI) used by the service (terminal question), the control program and stfu-ok's window; stfu-ok's architecture
  rule allows it in adapter.ui.playlistservice; (b) only the service and the control program set up; stfu-ok's
  window asks and starts the control program. Recommendation: (a).
- [x] Q326 (PS9) How the service knows a service manager started it (then it never asks, Q306). Options: (a) the
  definitions it writes start it with `--stfu.playlistservice.managed`; besides, systemd's INVOCATION_ID and
  launchd's XPC_SERVICE_NAME count; asked only with a console (System.console()) and without these; (b) only the
  environment variables. Recommendation: (a), it works the same on all three systems.
- [x] Q327 (PS9) Windows system service account (Q310 a, Q311 a). A task "at system start" as the user without a
  stored password needs the logon type S4U: it runs without a login but reaches only local files, so the token file
  of Q291 is used instead of the Credential Manager. Options: (a) S4U; (b) as SYSTEM (other data folder, against
  Q311). Recommendation: (a).
- [x] Q328 (PS9) Language of the terminal question. Options: (a) German on a German system, else English (the
  service's logs stay English); (b) German only. Recommendation: (a).
- [x] Q329 (PS9) Java and JAR in the definitions. Options: (a) the Java and the JAR the service runs from now; the
  control program shows "Einrichtung erneuern" when one of them no longer exists (after an update or a move);
  (b) a fixed path from the packages (comes only with G and LR). Recommendation: (a).
- [x] Q330 (PS10) There is no release workflow and no desktop package yet (they come in G5, G6, E13b). Options:
  (a) PS10 builds both JARs under their release names (stfu-ok-playlistservice.jar, stfu-ok-playlistservice-control.jar)
  and writes the server guide, the ready files and the Dockerfile; the GitHub release assets, the control program's
  start entry in the desktop packages and its Automatic Update are added to the PLAN items G1-G6 and E13b;
  (b) PS10 waits until after G. Recommendation: (a).
- [x] Q331 (PS10) "The service only reports a new version" (Q294 a) needs the release check of stfu-ok's Updater
  (stfu-adapter-updater). Options: (a) it moves to E13b together with the control program's Automatic Update (no
  release to find yet); (b) the release check moves into a shared module now and the service logs a new version once
  a day and tells it through GET /version (an API addition). Recommendation: (a).
- [x] Q332 (PS10) Language of the server guide. Options: (a) English, like the README; (b) German, like the app.
  Recommendation: (a).

## Open questions from KB1 (DEC Q260 c, Q261 a, Q262 a)
- [x] Q333 (KB1) macOS. Desktop apps there use Cmd, and a terminal on macOS gets Ctrl but never Cmd. Options:
  (a) the JavaFX windows use Cmd where the table says Ctrl (JavaFX's "Shortcut" key), the console always Ctrl; the
  table avoids the letters macOS keeps for Cmd (H hide, M minimize, W close window) and puts Einstellungen on
  Cmd+, as usual there; (b) Ctrl on macOS too, the same as everywhere. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q334 (KB1) Keys besides Ctrl+letter. Options: (a) the usual keys that are not letters too: Enter for the
  default button, Esc for cancel or close (and to leave a text field, Q261), Del removes the focused list item, F2
  edits it, F5 refreshes, F10 opens the menu bar (Q262), arrows, Tab and Space move and toggle; (b) only Ctrl+letter
  plus Enter, Esc, Tab, arrows, Space and F10. Recommendation: (a), as they are what people try first; each also has
  a Ctrl+letter or a menu entry, for terminals that keep an F-key. Answered (a), owner 2026-12-26.
- [x] Q335 (KB1) The same letter in several windows. About 15 Ctrl letters are free per window. Options: (a) a letter
  keeps one meaning wherever the command is the same kind (for example Ctrl+S Speichern, Ctrl+N Neu/Hinzufügen,
  Ctrl+R Aktualisieren, Ctrl+Q Beenden), and a letter used only in one window may mean something else in another;
  (b) every letter has one meaning in the whole app. Recommendation: (a), (b) runs out of letters. Answered (a), owner 2026-12-26.
- [x] Q336 (KB1) Commands of list items (queue entries with their "Aktionen" menu, templates, paths, the archive, the
  playlist service's tasks and channels). Options: (a) a list has a focused item moved with the arrow keys; the
  item's commands have shortcuts that act on it, and Enter on a queue entry opens its "Aktionen" menu; (b) the item
  commands only through the item's menu. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q337 (KB1) Tabs (the main window's three tabs, the templates window, the video editor, the playlist service
  window). Options: (a) Ctrl+PageDown and Ctrl+PageUp switch tabs in both views (a terminal with tabs of its own may
  keep them; the mouse and, in the main window, the menu remain); the main window's tabs also get menu entries with
  a shortcut; a tab's commands work only while it is shown; (b) other. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q338 (KB2) The first menu of the main window after the regrouping (Q262 a). Options: (a) "Datei" stays first
  with Einstellungen…, Mailversand and Beenden (KB4 already speaks of "Datei > Beenden"), then Uploads, Templates,
  Kanal, Hilfe; (b) no "Datei": Beenden ends the first menu "Uploads", Einstellungen gets a menu of its own.
  Recommendation: (a). Answered (a) with the order Datei, Kanal, Templates, Uploads, Hilfe (owner 2026-12-26).

## Open questions from KB2 (answered by the owner 2026-12-26)
- [x] Q339 (KB2) How the menu writes a shortcut. JavaFX writes the keys in English on Windows and Linux ("Ctrl+E",
  "Delete", "Page Down"), also in a German menu; on macOS it uses the symbols (⌘E). Options: (a) the German key names
  from the ResourceBundle on Windows and Linux ("Strg+E", "Entf", "Bild ab"; English in the English UI), the symbols
  on macOS as JavaFX does; (b) JavaFX's English names everywhere, as many Java programs show them. Recommendation:
  (a): a German keyboard says "Strg", and the texts must come from the ResourceBundles; it costs one small class
  that describes a key for the menu. Answered (a), owner 2026-12-26.
- [x] Q340 (KB3) Helping users find the shortcuts outside the main window's menu. Options: (a) every button with a
  shortcut shows it in its tooltip ("Speichern (Strg+S)", key names as in the menu, Q339 a), and "Hilfe / Support >
  Tastenkürzel" opens an overview of the table of docs/analysis/12-shortcuts.md, grouped by window; (b) also a small
  menu bar in the windows with many commands and tabs: the templates window and the playlist service window; (c) a
  menu bar in every window. Recommendation: (a) and (b); dialogs keep their buttons, a menu bar there is unusual on
  every system. Answered (a) and (b), owner 2026-12-26.

## Open questions from KB3 (answered by the owner 2026-12-26)
- [x] Q341 (KB3) The default answer (Enter) of the yes/no questions made in code. Today "Ja" is the default
  everywhere. The accepted table says a question whose default would delete or overwrite gets the harmless answer as
  its default. These questions do something hard to undo with "Ja": Warteschlange leeren, Template endgültig löschen
  and Papierkorb leeren, the playlist service window's questions (Verknüpfung lösen, Aufgabe löschen, Alle löschen,
  Neuen Zugangsschlüssel erstellen; part D of KB3), and two that are not deletes: Beenden while uploads run (the uploads are
  cut off and resume at the next start) and trusting a new certificate of the playlist service. Options: (a) "Nein"
  is the default (Enter) and Esc answers "Nein" in all of them; (b) only the deleting ones, Beenden and the
  certificate keep "Ja"; (c) keep "Ja" everywhere. Recommendation: (a): Enter pressed by habit must not cut off
  uploads or trust a certificate either. The update question (Jetzt / Nach den Uploads / Abbrechen) keeps its default.
  Answered (a), owner 2026-12-26.
- [x] Q342 (KB3 part C) The menu bar of the templates window (DEC Q340 b). Options: (a) "Template": Neues Template,
  Duplizieren (Strg+D), Nach oben, Nach unten, Löschen, Alle löschen, ---, Speichern (Strg+S), Verwerfen, ---,
  Schließen (Esc); "Ansicht": the seven tabs. The list entries act on the templates list and show no key in the menu,
  as their keys act on the focused list (the buttons' tooltips name them); (b) like (a) plus a menu "Bearbeiten" with
  the commands of the slot, planned-videos and JAR lists; (c) only "Template", no "Ansicht". Recommendation: (a): the
  other lists' commands sit next to them, the menu covers the window's own commands and its many tabs. Answered (b), owner 2026-12-26.
- [x] Q343 (KB3 part D) The menu bar of the playlist service window (DEC Q340 b), shown in stfu-ok and in the control
  program. Options: (a) "Verbindung": Erneut verbinden (Strg+G), Einstellungen öffnen (Strg+E); "Kanäle": Kanal
  verknüpfen ..., Verknüpfung lösen; "Aufgaben": Aktualisieren (Strg+R), Neu ..., Bearbeiten ..., Löschen, Erneut
  versuchen, Alle löschen; entries whose key acts on a tab show no key in the menu (the tooltips name them), and an
  entry opens its tab first; (b) one menu "Playlistservice" with all of them; (c) only "Verbindung". Recommendation:
  (a). Answered (a), owner 2026-12-26.
- [x] Q344 (KB3 part E) Where the overview "Tastenkürzel" gets its list, and its key. Options: (a) a list in the
  resources (window, command, keys) that a test compares with the views, so it cannot drift; it also holds the keys
  made in code (the queue entry's Enter, F2, Del); opened by "Hilfe / Support > Tastenkürzel" and F1, the usual help
  key (a terminal delivers it); (b) read at runtime from the FXML files: no second list, but the keys made in code
  are missing; (c) like (a) without F1. Recommendation: (a). Answered (a), owner 2026-12-26.


## Open questions from KB4 (answered by the owner 2026-12-26)
- [x] Q345 (KB4) The tray icon's menu in stfu-ok (X8: "show the window, start/stop, quit"). Options: (a) "Fenster
  anzeigen", "Alles starten / Alles stoppen", "Warteschlange starten / stoppen", "AutoUploader starten / stoppen",
  "Beenden"; (b) only "Fenster anzeigen", "Alles starten / Alles stoppen", "Beenden"; (c) like (a) plus "Nach dem
  aktuellen Upload beenden". Recommendation: (a): the queue and the AutoUploader can be started on their own in the
  window too, and the tray is for the window being hidden. Answered (a), owner 2026-12-26.
- [x] Q346 (KB4) The queue entry's "Aktionen" button sits at the top right of the entry today (the HBox's default),
  so it is lower than the title and higher than the status text depending on the texts. Options: (a) centered
  vertically in the entry; (b) at the top, on the line of the title; (c) on the line of the status text.
  Recommendation: (a): it stays in the same place whatever the texts. Answered (a), owner 2026-12-26.

## Open questions from AC1 (answered by the owner 2026-12-26)
- [x] Q347 (AC1) The target. Options: (a) WCAG 2.2 level AA as it applies to desktop software (the way EN 301 549
  chapter 11 does), used as the checklist, without a formal conformance report; (b) a short own list (keyboard,
  spoken names, contrast, text size) without a standard; (c) a formal EN 301 549 conformance report.
  Recommendation: (a): a known, complete checklist, and nothing to certify. Answered (a), owner 2026-12-26.
- [x] Q348 (AC1) Screen readers on Linux. JavaFX talks to screen readers on Windows and macOS; for Linux (Orca) it has
  no bridge as far as its documentation says (AC2 confirms). Options: (a) accept it, write it as a known limit, and
  let the later console view (CLI phase) serve screen reader users on Linux (terminal screen readers read it);
  (b) look for a bridge in AC2 and decide then. Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q349 (AC1) The main window is a JFXPanel in a Swing window (a fixed decision). If AC2 finds that a screen reader
  does not reach JavaFX content inside it: (a) ask the owner again then, with the facts (for example: the main window
  as a JavaFX Stage like every other window); (b) decide now to move the main window to a JavaFX Stage in that case.
  Recommendation: (a): the facts first. Answered (a), owner 2026-12-26.
- [x] Q350 (AC1) Who checks with a screen reader. Opus cannot run one. Options: (a) Opus writes a checklist per window
  for NVDA or Narrator on Windows and VoiceOver on macOS, the owner runs it and reports, Opus fixes with tests;
  (b) automated checks only (names present, contrast computed), no screen reader run; (c) like (a), but only one
  system (which). Recommendation: (a). Answered (a), owner 2026-12-26.
- [x] Q351 (AC1) Text size. Today the app follows the system scaling only. Options: (a) keep that, and make sure every
  window works at 200 % system scaling (no cut-off texts); (b) also a text size setting of the app (100-200 %).
  Recommendation: (a): the system setting is where people already set it. Answered (a), owner 2026-12-26.
- [x] Q352 (AC1) High contrast. Options: (a) follow the system's high contrast setting where JavaFX reports it
  (Windows), with a high contrast style of the app's own colours; (b) no high contrast style, only the contrast
  rules of AC4. Recommendation: (a). Answered (a), owner 2026-12-26.

## Open questions from AC2 (docs/analysis/16-accessibility.md section 2a)
- [x] Q353 (AC2, from Q349 a) The main window, and the control program's window, are a JFXPanel in a Swing JFrame (a
  fixed decision). The facts (section 2a) say their JavaFX content most likely does not reach screen readers on any
  system; every other window (a JavaFX Stage) does on Windows and macOS. Options: (a) a two-minute check by the owner
  first: start stfu-ok on Windows with Narrator (Ctrl+Win+Enter) and Tab through the main window; does it read the
  buttons? Then (b) or (c) with the result; (b) if confirmed: the main window and the control program become JavaFX
  Stages like the other windows. Cost: the Windows taskbar progress (DEC G2) is attached to the Swing window today and
  needs another way (to be found, perhaps a native call), and the fixed decision in CLAUDE.md changes; (c) keep the
  Swing host and write the main window as a known limit for screen reader users (the app's central window).
  Recommendation: (a), then (b) if Narrator reads nothing: a main window a screen reader cannot read fails the goal of
  phase AC. Answered (a) then (b), keeping the Windows taskbar progress, owner 2026-12-27.

## Open questions from AC3 (WCAG 3.1.1 and 4.1.3 in JavaFX 27)
- [x] Q354 (AC3) Language of the windows (WCAG 3.1.1). Checked in the JavaFX 27.0.1.1 classes: the Windows bridge
  (WinAccessible) declares the UI Automation "Culture" property but never answers it, and the macOS bridge
  (MacAccessible) has no language attribute; so a JavaFX window cannot tell a screen reader its language, and the
  reader speaks with the voice of its own setting. Options: (a) a known limit, written with the others (README, user
  guide in AC6): the app's language follows the system's by default, so both match unless the user switches the app
  to another language; (b) report it to OpenJFX as a missing feature (the owner files it) and keep (a) until then.
  Recommendation: (a); (b) if you want to push it upstream. Answered (a), owner 2026-12-27.
- [x] Q355 (AC3) Announcements of changes the user did not focus (WCAG 4.1.3: a queue entry's step, the run state, a
  finished upload). Checked in the same classes: JavaFX raises no "live region" or "notification" event on Windows
  (only focus, selection, menu and text events) and no announcement on macOS (no
  NSAccessibilityAnnouncementRequestedNotification); so JavaFX cannot announce a status. Options: (a) a known limit,
  with what JavaFX can do instead: the status texts can be read where they are (in the queue entry and the run
  controls, each with a name), and the upload events (video found, upload started, finished, failed) already come as
  desktop notifications where the template turns them on (ADD 7), which Narrator and VoiceOver read; (b) native announcements: on macOS through NSAccessibilityPostNotification via
  the FFM API, on Windows only through JavaFX's internal accessibility objects (internal API, may break with any
  JavaFX update); (c) move the focus to the changed status (not recommended: it breaks WCAG 3.2.1 and the user's
  work). Recommendation: (a). Answered (a), owner 2026-12-27.

## Open questions from CS1 (C# script compatibility, docs/analysis/17-csharp-compatibility.md)
Reworked 2026-12-28 after the owner's plan (DEC "The legacy C# mode": a courtesy, nothing shipped, a hidden checkbox
per template, a red message when a requirement is missing, the template stays usable with every `<<< >>>` as "").
- [x] Q356 (CS1, answered: DEC "Answers to the CS1 questions") What the legacy mode uses of the user's old installation (analysis/17 P1). Options: (a) only its
  Roslyn DLLs (folder `lib`), run by a small host program of stfu-ok's own; stfu-ok's core keeps parsing `<field>`
  and `<<< >>>` and reports problems as it does for Kotlin; (b) the old app's whole ExpressionEvaluator from its
  STFU.Lib.Youtube.Automation.dll, called by the host: exactly the old results, but with the old error behavior
  (errors hidden, no timeout, analysis/17 1.3) and through the old app's internal classes. (Shipping a Roslyn of our
  own is ruled out by the owner's plan.) Recommendation: (a).
- [x] Q357 (CS1, answered: DEC "Answers to the CS1 questions") The three standard functions (ReadFile, FindNumber, RemoveLeadingZeros) in C#. Options: (a) read
  at run time from the user's STFU.Lib.Youtube.Automation.dll (its public StandardFunctions.GlobalFunctions):
  exactly the old functions, nothing of them in stfu-ok; that DLL becomes one more requirement; (b) stfu-ok's own C#
  port of their behavior, tested against the Kotlin port. Recommendation: (a), it fits "the user's installation does
  the work".
- [x] Q358 (CS1, answered: DEC "Answers to the CS1 questions") The host program (analysis/17 P2). Some small program of ours is needed in any case, because Java
  cannot load .NET DLLs; it is no .NET runtime, it runs on the .NET Framework that Windows brings (or that the user
  installs). Options: (a) a .NET Framework 4.8 console program (some 20 KB) in this repository, built and tested in
  the Windows CI job (new build dependencies: the .NET SDK there, and the Roslyn 1.3.2 NuGet packages for the host's
  tests only, never shipped), shipped in the Windows package; (b) a PowerShell script run by Windows PowerShell 5.1:
  no .NET build, but harder to test, and a group policy that blocks scripts stops it. Recommendation: (a).
- [x] Q359 (CS1) Where the language is chosen: answered by DEC "The legacy C# mode" (a checkbox per template, the
  folder once in the settings).
- [x] Q360 (CS1, answered: DEC "Answers to the CS1 questions") Old templates. The import of the old JSON templates (DEC Q15: script text unchanged, marked "needs
  conversion") is not built; D3 wrote only proposals (analysis/10). Options: (a) CS builds no import: a user creates
  the template in stfu-ok, ticks the box and pastes the C# scripts; (b) CS also builds the import, and an imported
  template with C# scripts gets the box ticked (it then runs as the owner's plan says, with or without the
  requirements); (c) the import gets a phase of its own later, independent of CS. Recommendation: (c): the import is
  useful without C# too (titles, tags, settings), and keeping it out keeps the courtesy small; without it, power
  users copy their scripts by hand.
- [x] Q361 (CS1, answered: DEC "Answers to the CS1 questions") Timeout (DEC Q84, 10 s per run). The host cannot stop a running C# script safely, so stfu-ok ends
  the host process. Options: (a) one host for all videos: a timeout ends it, the other videos' open sessions are
  lost, their later runs (cleanup scripts) give an error and are logged; (b) one host process per video: a timeout
  only hits that video, but every queued video keeps its own process (each some 50-100 MB, not measured) until its
  upload completes. Recommendation: (a).
- [x] Q362 (CS1, answered: DEC "Answers to the CS1 questions") Systems. Options: (a) Windows only: on macOS and Linux neither the folder setting nor the checkbox
  is shown (a template with the box ticked, for example from a shared database, shows the red message there);
  (b) every system, with no support of ours: the requirements check decides, so a user with Mono may make it work
  (never tried, not tested in CI). Recommendation: (a), since (b) would look like a promise.
- [x] Q363 (CS1, answered: DEC "Answers to the CS1 questions") The fixed decision in CLAUDE.md ("Scripts: Kotlin scripting host API with a custom script
  definition. No JSR-223."). Proposal: add "Legacy C# mode (DEC X12): on Windows, a template may run its scripts as
  C# through a separate .NET host process with the Roslyn DLLs of the user's own old stfu installation; stfu-ok
  ships neither; the core sees only the ScriptPort." Options: (a) yes, you change CLAUDE.md (or tell me to);
  (b) other wording. Recommendation: (a).
- [x] Q364 (CS1, answered: DEC "Answers to the CS1 questions") Problems in the legacy mode. When a requirement is missing, the C# preparation and cleanup scripts
  cannot run either, so they are skipped and every `<<< >>>` gives ""; `<field>` placeholders are filled as usual.
  When the requirements are met, a C# script can still fail (compile error, exception, timeout). Options: (a) as
  stfu-ok does for Kotlin (DEC QL14): each problem is logged and shown with the video (queue entry, template
  preview), a missing requirement once per video with the missing point; a block gives "", a failed preparation
  script keeps the session; a deliberate difference to the old app; (b) the old behavior: compile errors only in
  the log, a failed preparation script drops the constants and standard functions (analysis/17 1.3).
  Recommendation: (a).
- [x] Q365 (CS1, answered: DEC "Answers to the CS1 questions") "As hidden as possible". Options: (a) the checkbox only in the template's expert mode, as the last
  item of the scripts part, and only when a folder is set in the settings or the box is already ticked; the folder
  setting as the last item of the settings, in its own group "Veraltet"; (b) the checkbox always in expert mode;
  (c) the folder setting also only in an expert view of the settings, if one exists then. Recommendation: (a).
- [x] Q366 (CS1, answered: DEC "Answers to the CS1 questions") The words (German now, English in messages_en). Proposal: setting "Ordner der alten
  STFU-Installation (veralteter C#-Modus)" / "Folder of the old STFU installation (legacy C# mode)"; checkbox
  "Veralteter C#-Modus" / "Legacy C# mode", with a line under it that is always shown: "Nur für den Übergang: führt
  die Skripte dieses Templates mit der C#-Engine deiner alten STFU-Installation aus. Wird nicht weiterentwickelt.
  Schreibe die Skripte nach Kotlin um." / "For the transition only: runs this template's scripts with the C# engine
  of your old STFU installation. Not developed further. Rewrite the scripts in Kotlin."; the red message names the
  missing point and what to do, for example "C#-Modus nicht verfügbar: .NET Framework 4.6.1 oder neuer fehlt.
  Installiere es von Microsoft. Bis dahin bleiben alle <<< >>>-Blöcke leer." (red plus an icon and the text, read
  by screen readers, contrast as in AC2). Options: (a) as proposed; (b) other wording. Recommendation: (a).
- [x] Q367 (CS1, answered: DEC "Answers to the CS1 questions") The editor's "Systemfunktionen (read-only)" list in a template with the box ticked. Options: (a) it
  shows nothing extra for C# (power users know their functions); (b) it also lists the three C# functions.
  Recommendation: (a), it keeps the courtesy small.

## Open questions from CS2 (spike: Roslyn from an old installation)
- [x] Q368 (CS2, answered: DEC "Answer during CS2") How the spike runs. PLAN says "throw-away, never committed" and "on the Windows CI runner", but this
  machine has no .NET (no dotnet, no mono), and CI runs only what is pushed, so the spike needs a commit somewhere.
  The spike: a tiny .NET Framework 4.8 host, the Roslyn 1.3.2 NuGet packages (from nuget.org, as Q358 allows for the
  host's tests) laid out like an old installation (`lib` folder, no App.config of the old app), a stand-in DLL with
  StandardFunctions.GlobalFunctions (the real STFU.Lib.Youtube.Automation.dll is not in the repository, and
  legacy-csharp/ is never built), then a preparation script, a block and a cleanup script. Options: (a) a branch
  spike/CS2-roslyn with one commit holding only the spike and its own workflow (windows-latest); pushed, its run
  read, never merged into main, and deleted on GitHub afterwards only with your OK; "never committed" then means
  "never in main"; only the findings go to analysis/17; (b) as (a), but the workflow also uploads the built spike as
  a CI artifact, and you run it on Windows against your own old installation (the real files, needs you);
  (c) no spike: CS4 builds the host test-first and meets the risk there. Recommendation: (a); the check with your
  real installation stays in CS7.
- [x] Q369 (CS2, for CS4, answered: DEC "Answer during CS2") How the host is built. The spike built it with the C# 5 compiler that comes with .NET
  Framework (csc.exe, part of Windows), with no .NET SDK, calling Roslyn by reflection (analysis/17 section 6).
  Options: (a) as in the spike: no .NET SDK in CI or on the developer's machine, the host's tests are the ScriptPort
  contract tests run from Maven on the Windows CI job (the Roslyn 1.3.2 NuGet packages downloaded for them only);
  C# 5 and reflection make the host's code a little clumsier; (b) as Q358 assumed: an SDK-style project with the .NET
  SDK in the Windows CI job, current C#, a compile-time reference to Roslyn 1.3.2, and tests of its own in a .NET test
  framework. Recommendation: (a): fewer dependencies, and the whole of Legacy C# Support stays easy to remove.

## Open questions from AC5 (the owner's first run, docs/test-lists/AC5.md section 1b)

- [x] Q370 (AC5, answered: DEC "Answer during AC5") How AC5 ends. The owner could not sign in to YouTube, so most of the list is not checked yet, and
  will run it again after phase YT; the one finding (K2, the menu bar's menus read only as "Menu item") is fixed.
  Options: (a) AC5 is done now (K2 fixed, AC6's texts need no change for it), tagged step-AC5; a new step "AC5b
  Screen reader check after phase YT" at the end of phase YT (before phase G) runs the same list with a signed-in
  channel, fixes its findings with tests and updates the AC6 texts; BUG1 comes next as planned; (b) AC5 stays open
  (merged, no tag) until the owner's second run after phase YT, and BUG1, CS3 and the rest go on meanwhile.
  Recommendation: (a): the plan then shows what is open, and AC5's done-when holds for what could be checked.

## Open questions from BUG1 (docs/test-lists/BUG1.md)

- [x] Q371 (BUG1, answered: DEC "Answer during BUG1") How the tray works on KDE Plasma. Plasma shows AWT's XEmbed icon only through xembedsniproxy, and
  under Wayland no click reaches AWT (BUG1.md); the app's code never sees it. Options: (a) an own tray on Linux as a
  StatusNotifierItem with its menu (com.canonical.dbusmenu) on the session bus, through the dbus-java 5.2.2 the app
  already uses (no new dependency, but a new D-Bus protocol), in stfu-desktop-tray for both programs; used where a
  StatusNotifierWatcher has a registered host (Plasma on Wayland and X11; GNOME with its AppIndicator extension, as on
  Ubuntu; Xfce, Cinnamon, MATE and LXQt with their StatusNotifier support), so the check for a visible tray (Q271)
  becomes "a host is registered" on Linux; AWT stays on Windows and macOS, and on Linux where no host is registered
  but SystemTray.isSupported is true; probably split into two steps (icon and click, then the menu); (b) no new
  protocol: in a Plasma Wayland session (XDG_SESSION_TYPE wayland, XDG_CURRENT_DESKTOP with KDE) the tray counts as
  not visible: no icon, closing asks (KB4 P4); small, but Plasma's default session has no tray; (c) only a README
  note that Plasma users on Wayland turn on "Kein Tray-Symbol sichtbar" (not recommended: the default stays broken).
  Recommendation: (a): the only way to a tray that works on Plasma, and it also gives GNOME with the extension a
  tray. For (b) it would help to know whether a Plasma X11 session works with AWT (not checked here).

## Open questions from CS5 (docs/test-lists/CS5.md)

- [x] Q372 (CS5, answered: DEC "Answer during CS5") Where the real app gets the built host from. CS4 builds the host only in the tests (CS4 P3: Maven
  builds no C#), so a packaged or started stfu-ok has no host exe yet. Options:
  - (a) stfu-ok carries the host's C# source as a resource of `stfu-adapter-legacy-csharp` and compiles it on the
    user's machine the first time it is needed, with the `csc.exe` that comes with .NET Framework (the same compiler
    as in CI, part of every Windows 10 and 11), into the app data folder beside stfu.db
    (`legacy-csharp/stfu-ok-legacy-csharp-host.exe`). It compiles again when the source's SHA-256 changes (a new
    stfu-ok version). No build step on Windows, no exe in the package, no new dependency. A missing csc.exe or a
    failed compile counts as requirement 6 (DOTNET) with the reason. The first check takes a second or two longer,
    and an antivirus may look at the new exe;
  - (b) Maven builds the host on Windows (a new build plugin, for example exec-maven-plugin) and the Windows package
    (G1) ships the exe beside the app, found through `jpackage.app-path`. A release build then has to run on
    Windows, and a run from the IDE or from `mvn` needs a property naming the exe;
  - (c) CS5 takes the host's path from an application property `stfu.legacyCSharp.host` (blank: requirement 6 not
    met, "no host configured"), and how the exe gets into the package is decided in CS6 or G1.
  Recommendation: (a): the fewest connections to the rest of the app and the build (Q358: easy to remove later),
  the same compiler as the tested one, and nothing extra to package or sign. It reads Q358's "built in the Windows CI
  job" as "built and tested there for the tests, and built on the user's machine for use".

## Open questions from PS11 (docs/test-lists/PS11.md)

- [x] Q373 (PS11, answered: DEC "Answers before PS11"; owner 2026-12-29: no automatic start by default, but the "Starten" button and a checkbox to always
  start it when the window opens) When the checkbox starts the service (only the service on this computer, only
  while its state is "läuft nicht", the same way as "Starten"). Options:
  - (a) once per program start, the first time the window is shown; a service stopped with "Stoppen" stays stopped
    when the window is opened again from the tray; the hidden start with the login (Q320) starts nothing until the
    window opens;
  - (b) every time the window is shown, also when it is opened again from the tray (a service stopped with
    "Stoppen" starts again the next time the window opens).
  Recommendation: (a): the checkbox does what it says at the window's start, and "Stoppen" is respected.
- [x] Q374 (PS11, answered: DEC "Answers before PS11") Where the checkbox is and its default. Proposal: in the settings dialog, group "Playlistservice",
  under the folder and the JAR of "Der Playlistservice auf diesem Computer": "Beim Öffnen des Fensters starten,
  wenn er nicht läuft" / "Start it when the window opens if it is not running", off by default, stored in
  control.properties; disabled while "Ein anderer Playlistservice" is chosen. Option (b): beside "Starten" in the
  main window.
  Recommendation: the proposal: it is a setting like "Mit der Anmeldung starten", and the main window keeps its
  buttons.
- [x] Q375 (PS11, answered: DEC "Answers before PS11") The Google client data of a started service. The control program starts the service without
  `--stfu.playlistservice.google.client-file`; a release builds the client in (phase G), but a run from
  target/release refuses to start unless `STFU_GOOGLE_CLIENT_ID` and `STFU_GOOGLE_CLIENT_SECRET` are in the
  environment (the service inherits the control program's). Options:
  - (a) nothing changes; the README says so;
  - (b) the control program hands its own start argument `--stfu.playlistservice.google.client-file=<file>` on to
    the service it starts with `java -jar` (not through a service manager); so one command starts both until
    phase G builds the client in.
  Recommendation: (b): small, and it makes the owner's one-command start work now; the path is no secret.


## Open questions from CS7 (docs/test-lists/CS7.md)

- [x] Q376 (CS7, answered: DEC "Answers after CS7": a test JAR with a mocked YouTube account) Where the rest of CS7 goes. A3-A7 (the templates window with C# scripts), B5 (the taskbar) and
  most windows of B4 (200 %) need a signed-in channel: "Templates", the template bin, "Pfade" and "Playlists" are
  disabled until one is signed in (MainController.kt:95-98), and there is none before phase YT. Options:
  - (a) CS7 is done with what was checked; the rest moves into AC5b (after YT3), one Windows session with a
    signed-in channel; until then, every check by hand lists only what works without a sign-in;
  - (b) the same, but the rest of CS7 is a step of its own right before AC5b;
  - (c) a fake sign-in for the test JARs only (a channel that never talks to Google), so these windows open now;
    new test tooling that the spec does not have.
  Recommendation: (a): it is what the owner asked for (hands-on checks only when they are possible), and it puts
  every check that needs YouTube into one Windows session.
- [x] Q377 (CS7, owner request; answered: DEC "Answers after CS7": both programs, with BUG5) The new layout of the settings window: the group headings as a list on the left, the
  chosen group on the right (the owner's example https://i.sstatic.net/Dh4n8.png). Open points:
  - which programs: (a) stfu-ok only, (b) also the control program's settings (same style for both);
  - when: (a) together with BUG5 (the list layout makes the window short enough, so the height fix is done once),
    (b) a step of its own after BUG5.
  Recommendation: both programs, together with BUG5.
- [x] Q378 (CS7, DEC Q376; answered: DEC "Answers after CS7": one big Windows check, ensured first) When AC5b runs. DEC Q370 puts it at the end of phase YT, because it needs a signed-in
  channel; the mock JAR of CS7a gives one earlier. Options:
  - (a) AC5b runs with the mock JAR in the same Windows session as the rest of CS7, right after CS7a; phase YT
    keeps only what needs the real Google sign-in (the consent screen and its texts);
  - (b) AC5b stays after YT3 (DEC Q370), the mock JAR is only for CS7.
  Recommendation: (a): one Windows session instead of two, and the findings come before phases TI and MG build more
  windows on top.

## Open questions from BUG3 (docs/test-lists/BUG3.md)

- [x] Q379 (BUG3, answered: DEC "Answer during BUG3": (a)) How a menu of the bar gets its name read on Windows. Likely cause: our F10 (DEC Q262 a) opens the
  first menu's popup at once; the popup's item list is a "Menu" without a name, and the named buttons of the bar
  (K2) never get the reader's focus. Options:
  - (a) the popup of each menu of the bar gets its menu's text as its accessible text ("Datei, Menu"); F10 stays as
    DEC Q262 a says; it reaches into JavaFX's skin (the popup's item list), which a JavaFX update may change;
  - (b) F10 enters JavaFX's own menu-bar mode instead (the first menu marked and read, "Datei"; Down or Enter opens
    it), like F10 in Windows' own programs; changes DEC Q262 a, and on macOS JavaFX has no such mode;
  - (c) both: F10 as in (b) on Windows, and the popups named as in (a) for the arrow keys and every system.
  Recommendation: (a): it keeps F10 the same on every system and names every menu, also one opened with the mouse or
  the arrow keys.
- [x] Q380 (BUG3, answered: DEC "Answer during BUG3": (a)) How the fix is shown to work before the owner checks it (DEC Q378: nothing goes to the owner that
  is not ensured). Options:
  - (a) a test on the Windows CI runner: start a window with a menu bar, press F10, and read the name of the focused
    element over Windows' UI Automation (PowerShell); this proves what Narrator gets, without a sign-in;
  - (b) only the JavaFX test (the popup's accessible text), and the owner hears it in the big Windows check (CS7).
  Recommendation: (a), and the owner's check stays part of the big Windows check (no Windows start just for BUG3).

## Open questions from BUG3a (docs/test-lists/BUG3a.md)

- [x] Q381 (BUG3a, answered: DEC "Answer during BUG3": (a)) How to go on: the Windows test showed that UI Automation's focused element is the named bar button
  ("Datei", "Kanal"), so the fix of Q379 a would be a guess. Options:
  - (a) a Windows CI test that records what Narrator reacts to: UI Automation's focus-changed and menu-opened events
    while the first menu opens (F10), with each element's name and type, by a small listener (PowerShell, or C#
    compiled with the .NET Framework's csc as the legacy C# host tests already do); it shows which element is
    announced without a name; then Q379 a (or another fix) is made with that test as RED;
  - (b) Q379 a as decided, without proof; the owner hears it in the big Windows check;
  - (c) the owner tells exactly what Narrator says from F10 on (window, keys, every word), in the big Windows check,
    and BUG3a waits for it.
  Recommendation: (a): it finds the real cause on the CI runner, without a Windows start for the owner.
- [x] Q382 (BUG3a, answered: DEC "Answer during BUG3": (b)) Our F10 sends Windows no focus event (event recording, docs/test-lists/BUG3a.md): the first menu's
  popup opens, but Windows is not told where the focus is, so Narrator can only say the popup's type ("Menu").
  JavaFX's own F10 plus Down sends a focus event for the first entry. Options:
  - (a) Q379 a only (the popup's Menu element gets the menu's name); our F10 stays as it is;
  - (b) Q379 a, and our F10 also puts the focus on the first entry of the opened menu (as Down does after JavaFX's
    F10), so Windows gets a focus event: Narrator should then read the entry inside the named menu ("Settings...,
    menu item" in "File, menu");
  - (c) Q379 a, and our F10 marks the first menu without opening it (JavaFX's own F10, the same in all three
    windows); changes DEC Q262 a.
  Recommendation: (b): it keeps F10 as DEC Q262 a says and gives Windows what JavaFX's own Down gives it. The RED
  tests: the event recorder on the Windows CI runner sees, after our F10, a focus event on the first entry inside a
  Menu named "File" (today: no event), and after JavaFX's F10 and Down a Menu named "File" around the entry (today:
  no name).
- [x] Q383 (BUG3a, tests 10 and 12; answered: DEC "Answer during BUG3": (a)) What Windows gets when the arrow keys open another menu. Seen on the Windows CI
  runner (docs/test-lists/BUG3a.md): a focus change in the same pulse as the popup opens never reaches Windows, one
  pulse later it does. JavaFX's arrow key right in an open menu opens the next menu of the bar and on purpose focuses
  no entry ("selection should be reset"), so Windows gets no event at all (test 10). The arrow key right on a sub menu
  entry opens the sub menu and focuses its first entry in the same pulse, so Windows misses it too (test 12). Options:
  - (a) every popup of a menu bar that opens with the keyboard gets the focus on its entry one pulse later: the next
    menu (right, left) on the entry Down reaches, a sub menu on its first entry as JavaFX already chooses; Narrator is
    led into each menu as in Windows' own programs; a menu opened with the mouse is not changed;
  - (b) as (a), but also a menu opened with the mouse gets the focus on its first entry (simpler: no telling apart);
  - (c) only F10 (Q382 b); tests 10 and 12 are dropped as beyond BUG3a, with the owner's OK (a test may not be
    deleted without it).
  Recommendation: (a): the arrow keys are how a screen reader user moves through the menus, and it matches Windows.
- [x] Q384 (BUG3a, test 7; answered: DEC "Answer during BUG3": (a)) A disabled first entry. Test 7 says our F10 skips a disabled first entry, but P4 says
  "the entry Down reaches", and JavaFX's Down skips separators and hidden entries, not disabled ones (a screen reader
  then reads the entry as unavailable, as in Windows' own menus). Today no first menu starts with a disabled entry
  ("Einstellungen..." is always enabled). Options:
  - (a) as Down: a separator or a hidden entry is skipped, a disabled one gets the focus; test 7 changed to that;
  - (b) a disabled entry is skipped too, as test 7 says (own code instead of JavaFX's Down).
  Recommendation: (a): the same as the arrow keys and as Windows' own menus.

## Open questions from BUG4 (docs/test-lists/BUG4.md)

- [x] Q385 (BUG4, test 9; answered: DEC "Answer during BUG4": (a)) Enter in the folder field. P1 says a typed folder is checked "on Enter", but in the settings
  dialog Enter already saves and closes it (Enter starts the main button, KB): test 9 saw `saveFolder` on Enter. The
  saved folder is checked when the dialog opens again and in the templates window. Options:
  - (a) Enter stays "Speichern" as in every dialog; the Enter part of test 9 is dropped (the check when the field is
    left stays);
  - (b) Enter in the folder field only checks and does not save (the one field where Enter does not save).
  Recommendation: (a): Enter means the same in every dialog, and the check on leaving the field covers typing.

## Open questions from BUG5a (docs/test-lists/BUG5.md)

- [x] Q386 (BUG5a, P2, test 7; answered: DEC "Answer during BUG5a": (a)) How far the main window's lists shrink. Measured (headless, the main view at 640 x 512,
  a 1280 x 1024 screen at 200 %): everything but the list (menu, tabs, run controls, speed row, status bar) takes
  about 153 px, a queue entry about 90 px (its 72 px picture and padding), so about 4 entries fit; P2's "room for 5
  rows" and test 7's "no vertical scrolling at 640 x 512" cannot both hold for the queue. Options:
  - (a) the queue keeps room for 3 entries, the watched paths and the videos not to upload 5 rows; at 640 x 512 the
    window does not scroll (test 7 as written, with 3 for the queue);
  - (b) 5 rows for every list; below that the window scrolls (at 640 x 512 a little, test 7 changed to that);
  - (c) the lists shrink down to 1 row, so the window scrolls only on very small screens.
  Recommendation: (a): at 200 % on a 1920 x 1080 or 1280 x 1024 screen nothing scrolls, and the queue still shows
  several entries.
- [x] Q387 (BUG5a, DEC Q386 a; answered: DEC "Answer during BUG5a": (a)) The watched paths. Measured (headless): a queue entry is 89 px, a watched path entry
  91 px (five lines of text), a row of the videos not to upload 24 px (header 26 px); at 640 x 512 the lists have
  about 343 px (the rest of the window 153 px, a horizontal scroll bar 16 px: the archive's columns are wider than
  640 px, as before). The tab area is as high as its highest tab, so the paths list counts even while the queue is
  shown. 5 path entries need about 455 px. Options:
  - (a) the watched paths keep room for 3 entries like the queue (the same size); the videos not to upload 5 rows;
    at 640 x 512 nothing scrolls vertically;
  - (b) 5 path entries as DEC Q386 a says; then at 640 x 512 the window scrolls by about 110 px.
  Recommendation: (a): it is what Q386 a was for (nothing scrolls at 200 %), and the two lists have entries of the
  same size.
- [x] Q388 (BUG5a, replaces the numbers behind Q386 a and Q387 a; answered: DEC "Answer during BUG5a": (a)) How far the main window's lists shrink, measured again.
  Q386 and Q387 were answered on a wrong number: the rest of the main window is not 153 px but about 238 px (menu bar
  27, tab header and padding 72, run controls 69, speed row 23, spacing 16, status bar 31; measured part by part,
  headless; the 153 px came from a list measured in a stretched window). A queue entry is 89 px, a watched path entry
  91 px. At 200 %: a 1920 x 1080 screen is 960 x 540, minus the taskbar and the maximized window's title bar the
  content has about 485 px, so the lists have about 247 px; a 1280 x 1024 screen (640 x 512) also needs a horizontal
  scroll bar (16 px: the run control buttons are 915 px wide, the archive table 942 px, as before), about 230 px.
  Options:
  - (a) the queue and the watched paths keep room for 2 entries (about 180 px), the videos not to upload 5 rows; at
    200 % on both screens nothing scrolls vertically; test 7 measures a 960 x 485 window;
  - (b) 3 entries as decided; at 200 % the window scrolls vertically by about 25 px (1920 x 1080) to 40 px
    (1280 x 1024);
  - (c) (a), and also no sideways scrolling at 640 px (the run control buttons wrap onto two rows, the archive table
    scrolls inside itself); the extra button row takes about 30 px, so at 640 x 512 only 1 entry fits without
    vertical scrolling: a bigger change, better as its own step.
  Recommendation: (a): it keeps what Q386 a was for (nothing scrolls at 200 %), and 2 entries still show the queue.

## Open questions from CS7a (DEC "Answers after CS7": a mock JAR next to the snapshot JAR)

Read in the code (2026-12-30): stfu-ok's YouTube adapter gives five ports: the sign-in (`AuthorizationPort`), the
upload (`UploadPort`), the playlists (`PlaylistSourcePort`), categories and languages (`CategoryLanguageSourcePort`)
and the mails over Gmail (`MailNotificationPort`); the wiring is `GoogleConfiguration` in stfu-app. stfu-testkit has
a fake of each (`FakeAuthorizationPort`, `FakeUploadPort`, ...). The Windows test JARs so far were made by hand (the
Windows JavaFX JARs swapped into the boot JAR); there is no build for them.

- [x] Q389 (CS7a, answered: DEC "Answers during CS7a") How the mock JAR is built and kept out of a release. Options:
  - (a) a module of its own, `stfu-ok-mock` (depends on stfu-app and stfu-testkit): its Spring configuration replaces
    the Google adapter's beans with fakes; `mvn package` builds `stfu-ok-mock.jar` in its target folder next to
    stfu-app's JAR; the release (phase G) packages only stfu-app, and an architecture test keeps stfu-app free of it;
  - (b) one JAR with a start switch (`--stfu.youtube=mock`): simpler, but the fakes would be in the release JAR;
  - (c) a Maven profile (`-Pmock`) that builds stfu-app with the fakes instead of the YouTube adapter; one build makes
    one of the two JARs, not both.
  Recommendation: (a): both JARs from one build, the regular one unchanged, and nothing of the mock in a release.
- [x] Q390 (CS7a, answered: DEC "Answers during CS7a") The Windows test JARs. Options:
  - (a) the build makes the Windows variants too when asked (`mvn package -Pwindows-test`, JavaFX for Windows chosen
    by its classifier): `stfu-ok-windows-test.jar`, `stfu-ok-mock-windows-test.jar` and the control program's, on
    Linux, without swapping JARs by hand;
  - (b) the Windows CI job builds them and keeps them as a workflow artifact for download;
  - (c) by hand as before.
  Recommendation: (a): one command on this machine, and the JARs are the same every time.
- [x] Q391 (CS7a, answered: DEC "Answers during CS7a") What the mock does. Proposal, each point open:
  - signed in from the start to a test channel "stfu-ok Testkanal (Mock)"; "Verbindung lösen" and "Anmelden" work
    without a browser; the mail sign-in likewise ("test@example.invalid");
  - an upload runs about 10 s per video with its progress (taskbar included) and then succeeds; the video gets a
    made-up id; nothing leaves the computer;
  - playlists: three made-up ones ("Testplaylist 1" to "3"); categories and languages: the fixed list of the fake;
  - a mail notification is only written to the log;
  - its own database and log by default (`stfu-mock.db` in the app data folder), so a real setup is never touched;
  - the window titles say "(Mock)", so the two JARs are never mixed up.
- [x] Q392 (CS7a, answered: DEC "Answers during CS7a") The playlist service and the control program. W13 of the check (the playlist service window with
  channels and tasks) and the control program's channels need a running playlist service with a signed-in channel,
  and the service talks to Google itself. Options:
  - (a) a mock JAR of the playlist service too (`stfu-ok-playlistservice-mock.jar`): a test channel, its playlists, a
    task runs at once; the control program needs no mock of its own (it only talks to the service);
  - (b) no mock for the service now: W13 and the control program's channel lists stay for a check with a real Google
    sign-in (phase YT);
  - (c) as (a), but later, as a step of its own after CS7a.
  Recommendation: (a): the big Windows check then covers every window, as asked ("test the whole app").

## Open questions from CS7b (DEC Q378: one big Windows check, ensured to work before the owner gets it)

What the list covers (read 2026-12-30): the rest of CS7 (A3-A7: a C# template run with the owner's old installation;
B5: the taskbar progress; the rest of B4: every window at 200 %), the whole AC5 list (W1-W15 for stfu-ok, C1-C3 for
the control program: names, focus order, "on focus / on input", menus, questions, tray), and the checks of the fixes
since (BUG3a menu names, BUG4 Legacy C# recheck, BUG5a windows inside the screen, BUG5b settings pages). The Windows
CI runner can already drive a real JavaFX window with the robot and read what Windows' UI Automation gets
(MenuNamesWindowsIT, uia/record.ps1); it has no screen reader, no high contrast theme set and no old stfu installation.

- [x] Q393 (CS7b, answered: DEC "Answers before the CS7b test list": as recommended) How the items are shown to work before the owner gets the list. Options:
  - (a) Windows CI tests for every item that UI Automation can see: each mock JAR's window opened as the list says
    (menu, keys), then its controls' names and types, the focus order with Tab, what a key does, read over UI
    Automation; plus JavaFX tests (headless, every system) for the rest (texts, enabled states, which page or tab);
  - (b) only JavaFX tests (headless): fast and on every system, but not what Windows hands to a screen reader;
  - (c) (a) for one smoke pass per window (it opens from the menu, its title and first focused control reach UI
    Automation) and (b) for the details.
  Recommendation: (c): every window is seen on real Windows once, and the many details stay fast tests; (a) would be
  a very large step.
- [x] Q394 (CS7b, answered: DEC "Answers before the CS7b test list": as recommended) Items no machine can check: what Narrator or NVDA speaks, how high contrast and 200 % look, the
  taskbar's progress bar, the C# template with the owner's own old installation. Options:
  - (a) they stay in the list, marked "by hand", each with what CI did check for it (for example the name Windows gets,
    the window's size inside the screen, the progress the taskbar interface was given);
  - (b) they are left out: the owner checks nothing by hand, and these points stay unchecked until a later step.
  Recommendation: (a): the owner then checks only what a person must, and knows what is already shown.
- [x] Q395 (CS7b, answered: DEC "Answers before the CS7b test list": as recommended) Which JARs the check uses. Proposal: `stfu-ok-mock-windows-test.jar`,
  `stfu-ok-playlistservice-control-windows-test.jar` and `stfu-ok-playlistservice-mock.jar`, all from
  scripts/windows-test-jars.sh and `mvn package` of one commit; the real `stfu-ok-windows-test.jar` only for the
  items that must not see the mock (none known). Options: (a) the proposal; (b) also every item once with the real JAR
  where it needs no sign-in.
  Recommendation: (a): one set of JARs, one Windows session.
- [x] Q396 (CS7b, answered: DEC "Answer during CS7b": (a), found by test 5 on the Windows CI runner, run 52778235073) Five windows open with the focus on a
  control that has no name for UI Automation, so a screen reader says only its kind: the template list ("Templates"),
  the path list ("Pfade"), the file list ("Videos hinzufügen"), a table row ("Programme wählen", DataItem) and a pane
  ("Neue Funktionen"). Cause: no ListView or TableView of either program has an accessible name (JavaFX on Windows
  takes a Label's labelFor as the name only for text fields and combo boxes), a table row has none either, and the
  audit (AccessibilityAudit) checks names only of buttons, images and fields. The other windows passed only because
  their focus starts elsewhere; Tab to their tables gives the same gap. Options:
  - (a) fixed inside CS7b: the audit also asks a name of every list and table; each gets the text of its visible
    label (labelFor), or a new a11y text where it has none; table rows are named by their cells' texts; "Neue
    Funktionen" starts on a named control; then test 5 is green and CS7b ends;
  - (b) a bug step of its own (BUG6, test list with every new name, Gate), CS7b waits for it;
  - (c) left out of the check: point 1 of these windows marked as known to fail.
  Recommendation: (b): it touches every list and table of both programs and adds texts you have not seen, as BUG3-5
  each had their own list; (c) would hand you a check that is known to fail (Q378).
- [x] Q397 (CS7b, answered: DEC "Answer to Q397": a new choice, Markdown notes with a GitHub link, found by test 5 on the Windows CI runner, run 52789779164) The release notes ("Neue Funktionen", the
  update window too) are a WebView (DEC Q224), and JavaFX does not hand a WebView's content to Windows' UI
  Automation: only its scroll bar is there, so a screen reader cannot read the notes at all on Windows. CS7b opens the
  window on "Schließen" (a named control) and leaves the item "the notes can be read line by line" out of the check.
  Options:
  - (a) the notes are shown as JavaFX text (the HTML's headings, paragraphs, lists and links turned into labels and
    hyperlinks), which UI Automation reads; a step of its own;
  - (b) the notes stay in the WebView, and a button "Im Browser öffnen" shows them in the system browser, which a
    screen reader can read;
  - (c) as it is.
  Recommendation: (a): the notes are short release texts; one window that every reader can read.

## Open questions from RN1 (docs/analysis/19-naming.md)
- [x] Q398 (RN1, answered: DEC "Answers to the RN1 questions": (b)) The prefix of the config keys (`stfu.database.file`, `stfu.playlistservice.folder`,
  `stfu.control.hidden`, ..., section 2) and the environment variables (`STFU_DATABASE_PASSWORD`,
  `STFU_GOOGLE_CLIENT_ID`, ..., section 3). Spring's documented rule turns a key into a variable by replacing dots
  with underscores and dropping dashes: `stfu-ok.database.file` gives `STFUOK_DATABASE_FILE`. Options:
  - (a) `stfu-ok.` keys and `STFU_OK_*` variables. It reads like the name. RN3 tests for each key that Spring binds
    its `STFU_OK_` variable; where it does not, that key goes back to you;
  - (b) `stfuok.` keys and `STFUOK_*` variables. One word, like the package `ink.stroh.stfuok`; Spring's rule maps
    them one to one;
  - (c) keep `stfu.` and `STFU_*`.
  The JavaFX node keys (`stfu.a11y.*`, `stfu.reflow`, section 6) follow the prefix chosen. Recommendation: (b): the
  same spelling for keys and variables, and no rule that depends on how Spring treats a dash.
- [x] Q399 (RN1, answered: DEC "Answers to the RN1 questions": (b); overrides DEC Q72 if not (c)) The file names (section 4). Options:
  - (a) `stfu.db` becomes `stfu-ok.db`, the backups `stfu-ok-<time>-v<n>.db`, the mock's `stfu-mock.db` becomes
    `stfu-ok-mock.db`, the style sheet `ui/stfu-ok.css`; `credentials.enc` keeps its mark `STFUCRD1`;
  - (b) as (a), and `STFUCRD1` becomes a new mark (existing `credentials.enc` files can no longer be read: sign in
    again);
  - (c) only the internal style sheet; `stfu.db`, its backups and `stfu-mock.db` keep their names.
  Recommendation: (a): every file in the folder `stfu-ok` then says stfu-ok, and the mark is never shown.
- [x] Q400 (RN1, answered: DEC "Answers to the RN1 questions": (a), and the name in capital letters wherever the user sees it) The texts that call the new app "STFU" (section 5): the window title "Neue Funktionen des STFU" /
  "New features of STFU" and the browser page after the Google sign-in, "STFU – Google-Anmeldung" and "... zu STFU
  zurückkehren". Options:
  - (a) "STFU-OK" in all of them: "Neue Funktionen von STFU-OK" / "New features of STFU-OK", "STFU-OK –
    Google-Anmeldung", "... zu STFU-OK zurückkehren", the way the texts already write "STFU-OK Playlistservice"
    (DEC Q298);
  - (b) "stfu-ok" in all of them (and `main.close.question` to "stfu-ok" too);
  - (c) as they are.
  `templates.header.jars` writes "stfu-ok" and `main.close.question` "STFU-OK". Under (a), should
  `templates.header.jars` become "STFU-OK"? Recommendation: (a), with `templates.header.jars` as "STFU-OK": one
  spelling in every text.
- [x] Q401 (RN1, answered: DEC "Answers to the RN1 questions": nothing in the app; Claude may rename the owner's files by hand after RN3) Your own data from earlier runs: after RN3 the app no longer finds a `stfu-ok/stfu.db` (Q399 a/b),
  a `database.properties` with `stfu.` keys (Q398 a/b) or set `STFU_*` variables, and starts empty. Options:
  - (a) nothing in the app; the README's RN3 note says what to rename by hand (or start fresh), as no release has
    the old names;
  - (b) a script `scripts/rename-old-names.sh` (and `.ps1`) that renames the files and the keys of
    `database.properties`;
  - (c) the app renames them once at start (a migration the phase wanted to avoid).
  Recommendation: (a): only your test data has the old names.
- [x] Q402 (RN1, answered: DEC "Answers to the RN1 questions": (a)) The file number: the plan names RN1's file `docs/analysis/19-naming.md` and MG1's
  `docs/analysis/19-migration-assistant.md`. Options: (a) MG1's file becomes `20-migration-assistant.md` (PLAN.md
  changed); (b) both keep 19. Recommendation: (a).

## Open question from RN2 (the Windows CI runner)
- [x] Q403 (RN2, AC7 test 27, answered: DEC "Answer to Q403": (a), BUG6) `MockWindowsSmokeIT.shiftTabInTheReleaseNotesReachesTheNamedBrowserButton` fails on
  the Windows runner in 4 of 5 runs. RN2 does not touch it; the first AC7 run failed too. The runs:
  - AC7 52871852177: UI Automation said "Close" after Shift+Tab;
  - AC7 52874193780: green;
  - RN2 53017089439: JavaFX's "Im Browser öffnen" never counted as focused;
  - RN2 53019081540 and 53021275906: the window itself never counted as focused in JavaFX, also after a click on
    its title bar;
  - RN2 53023520916: UI Automation has the window in front, JavaFX moves the focus from "Schließen" to "Im Browser
    öffnen" (focus owner checked), and UI Automation still reports "Schließen" 10 s later.

  So on the runner JavaFX does not seem to know that its window has the system focus, and then it does not tell UI
  Automation about a focus change. Whether a real Windows desktop does the same is not known. The other smoke test
  only checks each window's first focus, which works. Options:
  - (a) merge RN2 with this one red test, and a bug step BUG6 looks into it (Windows only: JavaFX's window focus
    against UI Automation's, and whether Tab changes reach a screen reader at all);
  - (b) BUG6 first, RN2 waits;
  - (c) remove test 27; you check Shift+Tab to "Im Browser öffnen" with the screen reader in CS7 (W12).
  Recommendation: (a): RN2 is a rename and does not touch this test, and a screen reader that does not hear Tab is
  worth a step of its own. CS7's hand check then shows whether a real desktop has it too.

## Open questions from BUG6 (docs/test-lists/BUG6.md)
- [x] Q404 (BUG6, answered: DEC "Answers to the BUG6 questions": every sub window blocks the main window) "Neue Funktionen" from the Help menu while the window is already open (for example the one that
  opened at start) opens a second window with the same title. The two stand one behind the other. Found by the BUG6
  diagnostics on the Windows runner: test 27 pressed Shift+Tab in the older window behind, while UI Automation
  reported the new one in front. Options:
  - (a) one window: the menu brings the open window to the front (focus on "Schließen", as when it opens) instead of
    opening a second;
  - (b) as now: each click opens a window; only the test picks the new one.
  Recommendation: (a): two identical windows confuse, a screen reader user most of all.
- [x] Q405 (BUG6, answered: DEC "Answers to the BUG6 questions": (a)) "Prozesse wählen": Tab from the table lands on the check box of a row. UI Automation gets it
  without a name (ControlType.CheckBox, name ""), so a screen reader says only "check box, not checked". Q396 named
  the tick cell by its row, but the check box inside the cell can get the focus itself. Options:
  - (a) the check box takes its row's name (the texts of the row's cells, as the cell has it);
  - (b) the check box cannot get the focus by Tab; Space in the row ticks it;
  - (c) as now.
  Recommendation: (a): the same name as the cell, and Tab keeps working as today.
- [x] Q406 (BUG6, answered: DEC "Answers to the BUG6 questions": (a), else (b)) "Neue Funktionen": Tab from "Schließen" goes round to the notes area, and UI Automation gets it as
  a Pane without a name (CI run 53182714776). JavaFX names it by the heading ("Neue Funktionen dieser Version:", Q396
  a), but that name does not reach Windows. DEC Q397 says a screen reader cannot read the area; whether a nameless
  stop in the Tab order is accepted it does not say. Every other window passes BUG6's Tab check. Options:
  - (a) try a role that Windows names (the area as a read-only text area), checked on the runner; if UI Automation
    still gets no name, (b);
  - (b) accept it as part of Q397: the smoke test's Tab check leaves out the notes area, the window keeps starting
    on "Schließen" and Shift+Tab reaches "Im Browser öffnen";
  - (c) on Windows the notes area is not a Tab stop (keyboard users then lose Enter on a link in it).
  Recommendation: (a), else (b): a named stop tells a screen reader user where they are; (c) costs keyboard users.

## Open question from BUG8 (docs/test-lists/BUG8.md)
- [ ] Q407 (BUG8) The accepted P2 (the desktop UI step run again as a step of its own) does not bring the case of P1:
  in CI run 53317205897 the second step's first robot key arrived, every job green, so test 1 (RED) did not happen.
  In the spike the lost key came only from the second and later `mvn verify` inside the same job step (run
  53294437923: six jobs, in each the first command green, the five after it red in test 10, 30 of 30); a new step
  starts with the test window in front. P1 (press a lost key again) is written but not committed, since it has no red
  test yet. Options:
  - (a) P2 as one step that runs `mvn verify -pl stfu-ok-testkit,stfu-ok-adapter-ui -am` twice in a row (the real
    first run, then the second in the same shell, as in the spike); the step of its own is removed. The second
    command is then red without P1, as in the spike, and P1's case is tested in every Windows run;
  - (b) no P2: the step of its own is removed, P1 comes without a red test on the runner (the spike runs are its
    evidence), and P1's case is only exercised when a real run happens to have the terminal in front.
  Recommendation: (a): the RED the test list asks for, and the lost key keeps being tested; the cost stays about
  1.5 minutes per Windows run.
