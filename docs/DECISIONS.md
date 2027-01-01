# Decisions (owner's answers; they override docs/spec)

## Decided before the project started
- The C# source is copied to legacy-csharp/ (git-ignored, read-only,
  credentials redacted).
- The repository is created by the owner. Opus never pushes. (Replaced by
  R4: Opus pushes its branches.)
- Resuming uploads and taskbar progress are part of version 1.
- Safety rescan during native directory monitoring is part of version 1.
- Remote script editing is not designed now.
- The CLI will later offer as much as possible, only via the inbound ports.
- Commit format: <type>: <emoji> <title> plus optional body (details in CLAUDE.md).
- Maven coordinates and root package come from the generated skeleton: groupId ink.stroh, artifactId stfu-ok, package ink.stroh.stfuok.
- Target JDK: Java 25 (LTS). The Foreign Function & Memory API is final there.

## Scope of version 1
- All base features of the old app are in version 1, ported so that they run
  on Windows, macOS and Linux, unless listed below.
- Dropped: Twitter integration (no Twitter anymore).
- Design only, no adapter and no UI yet: the external playlist service. The
  option stays open through a port and a disabled pipeline step.
- Included in version 1: the Updater (Automatic Update), see QL8 below.
- Naming: always call it "Updater" or "Automatic Update" (in code, texts,
  docs and commits). Never "auto-updater", to avoid confusion with the
  AutoUploader, which is the main upload feature of the app.

## Answers to open questions
- QL1 Template syntax: YES. Keep <field> placeholders and <<< ... >>> code
  blocks. The code inside the blocks is Kotlin.
- QL2 Extra assemblies referenced by scripts: YES. Support extra JARs that the
  user lists, in version 1.
- QL3 Publish scheduling (weekday/time slots, skip days, start dates): YES,
  version 1.
- QL4 Move after upload and the underscore-ignore convention: keep both.
- QL5 YouTube playlists and add-to-playlist: YES. External playlist service:
  keep the option, do not implement it now.
- QL6 Twitter: dropped.
- QL7 Notifications: desktop notifications YES. Mail through the Gmail API the
  same way as the old app (sent with the user's own Google account).
- QL8 Updater (Automatic Update): YES, version 1, like all base features. It
  works on Windows, macOS and Linux. Where releases come from, how the
  update is installed per OS and how downloads are verified are open
  questions for step A9.
- QL9 End actions (shutdown) and wait-for-programs: YES, ported so they work on
  Windows, macOS and Linux.
- QL10 Upload bandwidth limit: YES, version 1.
- QL11 StandardUploader: it was an alternative to the AutoUploader. YES,
  available in version 1 (how it is packaged is decided in step A2/A9).
- QL12 Duplicate definition: path plus archive for now.
- QL13 Template selection: same as the C# app (closest matching directory,
  default template if none matches).
- QL14 Script errors: NO "needs attention". The result is empty, and the
  problem is written to the log with an explanation.
- QL15 Upload as a pipeline of steps with per-step retry and states: YES.
- QL16 Script editor with syntax highlighting: YES, version 1.
- Q1 StandardUploader (asked in A1): the legacy StandardUploader is a
  non-working stub. The manual add-videos queue of the main app is enough;
  there is no separate StandardUploader window, mode or launcher. This
  settles QL11.

## Answers from A9 (docs/QUESTIONS.md Q2-Q20, answered before B1)
- Q2 Account: an account is one Google identity; the channel is chosen per
  template (option b). Needs channel selection, which the old app did not
  have.
- Q3 Language: German until the user picks another language; more languages
  later.
- Q4 Sign-in without a local browser: print the auth URL and let the user
  paste the redirect URL (loopback still used). The OAuth receiver may bring
  its own embedded HTTP server dependency.
- Q5 License: none for now (no LICENSE file).
- Q6 Remote file browsing: not in v1 (later probably limited to allowed
  roots).
- Q7 Scripts: trusted code in process, with timeout, no credentials
  reachable.
- Q8 CLI (later): standalone runs with the instance guard; the upload
  routine ends when it is stopped.
- Q9 macOS watching: io.methvin directory-watcher if its maintenance looks
  fine, else own FFM binding to FSEvents.
- Q10 Updater: release source GitHub Releases; verification SHA-256 plus a
  detached signature checked with a built-in public key; install approach
  per OS (Windows installer, macOS app bundle, Linux "notify and link").
- Q11 Credential store: OS keyring library (for example java-keyring), with
  an encrypted file fallback using a machine-bound key.
- Q12 Dependencies: RichTextFX for the script editor, Jakarta Mail (Angus)
  for MIME, TwelveMonkeys ImageIO for WebP previews.
- Q13 Linux taskbar progress: a D-Bus library (for example dbus-java).
- Q14 Wait for programs: by process id, as in the old app.
- Q15 Old templates: import the script text unchanged, mark the template
  "needs conversion", keep it out of AutoUploader use until saved.
- Q16 Safety rescan misses: switch to polling after N misses in a time
  window; N and the window are application properties for now.
- Q17 Remote control (later): full control, pairing with a code, video
  files are transferred.
- Q18 Terminal libraries: decided when the CLI is planned.
- Q19 Help menu: no help links for now; release notes as HTML per language.
- Q20 OAuth scopes: the narrowest set that covers the features, if possible.

## Answers during B5
- Q21 Headless test client and events: option (a). B5 builds the test-only
  headless client that drives the use cases through the inbound ports;
  following events is added to the client in C2, together with the event
  port.

## Answers during C3 (test list accepted)
- Q22a ERROR is the "needs attention" state of spec/05; no separate state.
  The reason comes from an error code on the entry (C7).
- Q22b Pause is allowed in RUNNING, BROKE and QUOTA_REACHED.
- Q22c The queue also gets unskip, reset and remove (old app features).
- Q22d New result category CONFLICT (outdated version).
- Q22e Page limit 1..500, offset >= 0.
- Q22f A minimal TemplateRepository (find by id) comes with C3; C4 extends it.
- Q22g Manually adding files to the archive is not part of C3 (see Q23).
- Q22h C3 is split into C3a (states, commands, versions, queries) and C3b
  (archive). Archive details accepted with the list: successful entries are
  archived on completion (SC7, triggered by C7); move back creates a new
  NOT_STARTED entry with the entry's own account (deliberate difference to
  the old "first account"); enqueueing a path that is in the archive is
  allowed, the archive check belongs to the AutoUploader scan (C5).

## Answers during C3b (test list accepted)
- Q23 Manually adding files to the archive belongs to C3b.
- Q24a A manual archive entry takes the account the caller gives (not the
  old "first account").
- Q24b Adding by hand skips paths that are already in the archive (the old
  app created duplicates); the queue is not checked, as in the old app.
- Q24c The template of a queue entry is optional. A manual archive entry has
  none; moved back, it is queued without a template (QL13 empty default).
- Q24d No title or metadata fields yet; they come with the metadata model
  (C4/C7), and moving back keeps them from then on.
- Q24e Archive entries have no version; delete and move back work by id.
- Q24f "Alle Videos als hochgeladen markieren" (old W8): C3b provides the
  adding, C5 the scan that archives every found file not in the queue.

## Answers during C4
- Q25 C4 reads the template model section of docs/analysis/06 and builds the
  template model with all fields found there.
- Q26 Path case rules per OS: case-insensitive on Windows and macOS,
  case-sensitive on Linux. The adapter injects the rule into the core. The
  same rule applies to duplicates (C5).
- Q27 Filter patterns match exactly, with only "*" and "?" as wildcards and
  the case rule of Q26. The .NET quirk ("*.mp4" matching "x.mp4x") is not
  ported (deliberate difference).

- Q28 (C4 test list accepted) (a) The template's mail address and
  notification flags are not in C4; C14 adds them (per-template settings).
  (b) Scripts start empty; the Kotlin header comes with C10. (c) The empty
  default template takes a fallback account given by the caller. (d) A
  match whose template no longer exists gives the empty default template.
  (e) Filter parts are split at ";", trimmed, empty parts ignored. (f)
  PathRules holds case sensitivity and separators. (g) Saving and deleting
  templates is not in C4; the template repository stays find-only.

## Answers during C5 (test list accepted)
- Q29a C5 is split into C5a (scan routine, filters, ignore rules,
  duplicates, mark all as uploaded) and C5b (readiness, ignore list for
  temporary files, change events, debouncing).
- Q29b The search order applies to all files of a directory (old app: per
  filter pattern). Q29c Subdirectories are visited in name order. Q29d Name
  order ignores case, ties in plain character order.
- Q29e The core logs through the JDK System.Logger (no framework).
- Q29f The empty template's fallback account in a scan is the scanned
  directory's account.
- Q29g The video extension check ignores case on every OS.
- Q29h "Mark all as uploaded" is a port operation (CONTROL_QUEUE), also for
  inactive directories, without readiness check, for the directory's account.
- Q29i Duplicates are checked in batches per directory.
- Q29j A file the user removed from the queue is found again by the next
  scan (old behavior, QL12).

- Q30 (C5b test list accepted) (a) AutoUploaderSettings: stability period
  default 5 s, minimum 1 s; ignore list "*.part;*.tmp;*.crdownload" in filter
  syntax; stored and edited later. (b) A file whose last change is at least
  the stability period old when first seen counts as stable at once. (c) A
  file that cannot be opened for writing is checked again every stability
  period. (d) A scheduler outbound port with a manual fake. (e) Hidden files
  are always skipped; events from hidden subdirectories count only with
  "search hidden". (f) C5b has a minimal start and stop of a run; full run
  control stays C13. (g) Changes after queueing or archiving cause nothing.

## Answers during C6 (test list accepted)
- Q31a Outbound port DirectoryChangeSource: watch(directory, recursive,
  listener) gives Active (cancel) or Failed (reason); the listener gets file
  changes, overflow and unavailable. Its contract test comes with the first
  real adapter. Q31b Polling interval default 10 s, minimum 2 s; safety
  rescan interval default 10 min, minimum 1 min, can be off; Q16 defaults:
  polling after 3 misses within 60 min (application properties). Q31c No
  per-directory override. Q31d An unavailable directory is probed (stat)
  every polling interval; when back, native is retried (native with an
  immediate rescan, else polling). A polling directory stays polling until
  the run restarts or it goes unavailable and returns. Q31e The mode per
  directory can be queried; event type DIRECTORY_MODE_CHANGED; every mode
  change is logged. Q31f Rescans are staggered (directory i of n first at
  interval * (1 + i/n)); one guard for all scans of a directory, a request
  during a scan becomes one follow-up scan. Q31g The core offers a "system
  resumed" trigger; the adapter detects resume later from a wall-clock jump.
  Q31h The adapters run all core calls on one single-thread executor; the
  core stays single-threaded. Q31i C6 is split into C6a (modes) and C6b
  (safety rescan); C6b needs no new test-list gate.

## Answer after C6b
- Q32 (b): files found by an overflow rescan are logged and counted for
  diagnostics, but do not count toward the switch to polling; only safety
  rescans and rescans after a resume count as misses. Not yet implemented
  (C6b behaves as (a)).

## Answers during C7 (test list accepted)
- Q33a Step order as in the old code: video, thumbnail, change details,
  playlist, playlist service (disabled in v1). Q33b Editing re-runs steps
  only while the entry is in the queue (edits during the run re-run the
  affected steps after the pipeline); a successful entry is archived at
  once (Q22h) and cannot be edited in v1. Q33c The queue entry gets a
  VideoDetails value (title, description, tags, category, language,
  license, privacy, publish time, embeddable, public stats, thumbnail path,
  playlist id), empty at first; C10 fills it from the template, E4 adds
  fields, C15 the playlist model. Q33d The upload port is asynchronous: a
  started step returns a cancel handle, progress and the result (success
  with video id, failure, quota, authorization failure) arrive on the core
  executor; its contract test comes with the YouTube adapter. Q33e Progress
  (confirmed bytes grew) resets the attempt counter; quota waits count as
  attempts; authorization failures are not retried. Q33f A quota wait
  holds back only the same account's jobs. Q33g Error codes on the entry:
  UPLOAD_FAILED, AUTHORIZATION_FAILED. Q33h The minimal runner starts only
  entries whose file exists, a paused job frees the slot, finished steps
  are remembered on the entry. Q33i Changed tags re-run the details step
  (the old app ignored them). Q33j C7 is not split.

## Answers during C8 (test list accepted)
- Q34a The upload port reports progress as confirmed bytes plus the opaque
  resume handle (video step only); the video step request carries the
  stored handle; a new outcome "session expired" covers a handle the server
  no longer knows. Q34b Fingerprint: file size and modification time, taken
  when the video step starts without a handle. Q34c The resume data is
  persisted on every progress report (one update per confirmed chunk).
  Q34d Progress is announced as UPLOAD_PROGRESS (bytes and size, never the
  handle). Q34e The routine's first start turns entries left RUNNING, BROKE
  or QUOTA_REACHED into INTERRUPTED. Q34f Notices RESTARTED_FILE_CHANGED and
  RESTARTED_SESSION_EXPIRED stay on the entry until it leaves the queue;
  cancel and reset clear them. Q34g A session-expired restart is not an
  attempt. Q34h "Never resume the same upload twice": the handle is cleared
  on video success, a rejected handle is never offered again, cancel, reset
  and move back never carry a handle, one step of a job at a time.

## Answers before C9 (bandwidth limit)
- Q35 (a): the limit is bytes per second in the setting and the upload
  port; the UI converts (kB/s, MB/s, decimal, like the old app).
- Q36 (a): like the old app, a switch (off by default) and a limit
  (default 1,000,000 B/s), kept in memory only and reset at every start.
- Q37 (a): one global limit, passed to each video and thumbnail step.
- Q38 (a): a change applies at once to the running step; the upload port
  can change the limit of a running step.

## Answers during C10 (test list accepted)
- Q39a Text inserted by a placeholder or code block is not evaluated again
  (the old app did; deliberate difference). Q39b Tags: split at ",", each
  tag trimmed, empty tags dropped (deliberate difference). Q39c A script
  problem writes one log entry with template, field, block number and
  reason, never the script text or results. Q39d The global extra-JAR list
  is passed in as configuration and stored later; the global list comes
  before the template's; paths are resolved in E1. Q39e The script session
  of a queued video stays in memory until its cleanup or until the entry
  leaves the queue; after a restart it is recreated (preparation and fields
  run again, SC13); C12 triggers the cleanup. Q39f The Kotlin script header
  is a German comment from the resource bundle, filled in by the template
  editor (F5); the core default stays empty. Q39g The timeout is enforced
  by the script adapter (E1); the core handles the timeout outcome.

## Answer after C10
- Q40 Moving a video back from the archive: an entry that was uploaded with
  a template is queued again without applying the template (empty details,
  no scripts; its template id stays as a reference). A manually archived
  entry gets a template by the normal path selection (QL13) among the
  watched directories of its account, else the empty default template, and
  is queued like any video (details, script session). Overrides Q24c for
  manual entries. Done in step C10b.

## Answer after C10b
- Q41 Bandwidth limit minimum: the limit is at least 1 byte per second; a
  lower value is not refused but replaced by 1. Done in step C9b.

## Answers during C11 (test list accepted)
- Q42a Time zone: the zone of the injected clock (the app sets the system
  zone); publish times and the suggestion are local times in it. Q42b
  Daylight saving: a nonexistent local time moves later by the gap, a
  doubled one takes the earlier offset. Q42c When skip days leave no list
  entry whose next occurrence lies after the previous time plus its skip
  days, the next entry in list order is taken. Q42d TemplateRepository gets
  an update operation to save the suggestion. Q42e AutoUploaderRun carries
  start options per directory (private upload, start date, start index)
  and global defaults; the start-times dialog is UI (later). Q42f In C11
  only AutoUploader videos get publish times; the add-videos dialog and its
  saving rules come with that dialog. Q42g A suggestion never set is the
  next full hour at the run start; it is stored only when a video advances
  it.

## Answers after C12 was blocked
- Q43 (a) The move target is decided when the video is queued (nearest
  directory with "move after upload", also from the add-videos dialog) and
  stored on the queue entry.
- Q44 (a) An entry moved back from the archive with its template runs no
  cleanup script and no move; a manual archive entry, which gets its
  template by path (Q40), is treated like a new entry.
- Q45 (a) After a successful upload, synchronously before the next job:
  cleanup script, move, archive with the new path, then one
  QUEUE_ENTRY_COMPLETED event per job with the final path (for C13, C14).
- Q46 (a) Move as in the old app: skip when the source is gone, create a
  missing target directory, numbered name " (2)", " (3)", ... before the
  extension, the entry's path becomes the new location. Deliberate
  difference: failures (move or cleanup) are logged at WARNING with the
  paths, the job stays successful, no notice. The file port gets "move" and
  "create directory".

## Answers during C13 (test list accepted)
- Q47a End actions: the old set (nothing, close the program, shut down the
  computer); no standby. Q47b Shutdown waits 60 s in the core (scheduler),
  announced with its due time and cancellable; closing the program runs at
  once. Q47c Paused and skipped jobs do not hold back the end. Q47d The end
  action is chosen per run, not saved, default "nothing". Q47e
  Finish-then-stop: the running job finishes (with its post-upload
  actions), then everything stops; no end action. Q47g A start-times query
  lists each active directory with whether its template schedules, its
  publish slots and the prefilled start date (suggestion if in the future,
  else the next full hour). Q47k An AutoUploader run covers the active
  directories of all accounts. Inbound RunControlPort; outbound
  EndActionPort and ProcessWatcherPort (by process id, Q14) with fakes.

## Answer after C13
- Q48 A queued video whose file is missing when it is its turn (first
  ready candidate of the routine) becomes ERROR with the job error
  VIDEO_FILE_MISSING, and the next job starts; it no longer waits as
  NOT_STARTED (changes Q33h, deliberate difference to analysis/04 1.4).
  Jobs further back stay untouched until their turn. ERROR does not hold
  back the end of a run (SC18); the user retries it once the file is back.

## Answer after C14 was blocked
- Q49 (a) A video's notification settings (eight flags: found, started,
  finished, failed for desktop and mail, plus the mail receiver) are copied
  from its template when it is queued and stored on the queue entry; later
  template changes do not affect queued videos. A video moved back from the
  archive with its template gets the template's current settings. Per-video
  editing comes with the queue UI.

## Answers after C15 was blocked
- Q50 (b) The channel's playlists (id, title, publishedAt) are cached per
  account and replaced as a whole only by a successful refresh; a failed
  refresh (quota, authorization, other) keeps the old list and returns an
  error code. Outbound: a "list playlists" port for the YouTube adapter and
  an account-scoped repository. Inbound: playlists of an account (READ, in
  YouTube's order) and refresh (CHANGE_CONFIGURATION). Refreshed at start
  for every account, on demand, and right after a sign-in (new).
- Q51 (a) Changing the playlist of a queued video whose playlist step ran
  adds it to the new playlist; it stays in the old one, and the same
  playlist twice gives a duplicate entry, as in the old app.
- Q52 (a) Playlist service: core only, no adapter, UI or wiring. The
  outbound port of analysis/07 3.5 without account linking; a settings
  value (enabled = false, host, port, user) stored and edited later, the
  password going to the credential store; the template keeps its service
  fields; the step stays always skipped, pinned by a test. The README notes
  that the old authorization handover needs a redesign.

## Answers after C16 was blocked
- Q53 (a) Taskbar progress counts bytes per batch: from the moment the
  indicator appears until it is cleared, progress = (bytes of the jobs
  finished in this batch + confirmed bytes of the running job) / (bytes of
  the jobs finished in this batch + sizes of all open jobs); open = in the
  queue, not skipped, not ERROR or CANCELED; a job whose video step is done
  counts as fully done; sizes come from the resume data or the file.
- Q54 (a) State by priority: "error" while any queue entry is ERROR (the
  value stays the batch progress); "paused" while the routine is stopped
  or waits (pause, quota wait, retry wait of a broke job) and open jobs
  remain; "indeterminate" while a job runs before its first byte progress;
  "normal" otherwise. Cleared when no open job and no ERROR entry is left.
  Deliberate differences to the old app: clearing instead of a full bar,
  and the error and paused states.
- Q55 (a) At most 4 value updates per second (250 ms, injected scheduler);
  state changes and clearing go out at once; the latest value is never
  lost (trailing update); equal values are not sent again. All accounts'
  uploads of the local machine count.

## Answers after C17 was blocked
- Q56 (a) A ManualUploadPort serves the add-videos dialog: prepare(account,
  files) evaluates and returns draft values (draft id, file, template,
  account, details, notification settings, move target); the core keeps
  only the script session and the template per draft id; applyTemplate
  (draft ids, template) re-evaluates; confirm(draft id + edited details +
  edited notification settings, in the UI's order) queues them in that
  order; discard(draft ids) drops them without a cleanup script; drafts
  neither confirmed nor discarded are dropped when the app ends.
- Q57 (a) A file with no nearest directory gets the account's default
  template (QL13), unlike the old dialog's empty template.
- Q58 (a) One publish schedule per template for the whole dialog session
  (all "+" rounds and "T"), start = the template's suggestion or the next
  full hour (Q42g); a draft gets the next slot when it is prepared or
  re-templated; reordering, removing or discarding gives no slot back;
  confirm saves the suggestion of each template that gave a slot to a
  confirmed draft; discard saves nothing.
- Q59 (b) prepare marks drafts whose file is already queued or archived;
  the user decides, confirm queues them anyway.
- Q60 (a) EditDetails also carries the notification settings (one version
  check for both).

## Answers after C18 was blocked
- Q61 (b) Versions follow Semantic Versioning (optional leading "v");
  pre-releases are offered only when the user opts in through a new
  setting (default off); drafts and tags that are no valid version are
  ignored and logged.
- Q62 (a) Accepting an update while uploads run asks: "Jetzt installieren"
  (stops the run; interrupted uploads resume after the restart), "Nach den
  Uploads installieren" (installs when the run ends, like an end action),
  or cancel.
- Q63 (a) Headless run modes check and log "update {v} available" only;
  they never download or install.
- Q64 (a) Outbound ports with plain types: release source (latest release:
  version, release notes per language if published, download, checksum
  and signature locations for this platform, or "notify only" with a web
  link), downloader, verifier (SHA-256 and signature in the adapter, which
  holds the public key), installer ("started, the app must exit" or
  failed; backup and rollback per OS in the installer or helper). The core
  compares, asks, never installs unverified (a failed verification
  deletes the download), hands over, then asks the app to exit through an
  event.
- Q65 (a) The version of the last start is stored; a start with a newer
  version shows the release notes once, besides the old setting.
- Q66 (b) A failed check is logged only; a failed download, verification
  or hand-over shows an error (stable codes) and the app continues; the
  dialog offers "try again"; nothing is retried automatically.

## Answers after D1 was blocked
- Q67 (a) Data access: Spring's JdbcClient with hand-written SQL kept to
  the portable subset and explicit row mappers in the adapter; the same
  SQL runs in the contract tests on both vendors. No dialect layer.
- Q68 (a) Instants as epoch milliseconds (BIGINT) on both vendors;
  wall-clock times as ISO text plus a zone id.
- Q69 (a) Enum columns are TEXT without CHECK constraints; the adapter
  maps names and rejects unknown values when reading.
- Q70 (a) An account table now (channel id, title, region, mail
  permission; no tokens) and an AccountRepository port (save, find, list)
  with a contract test; the sign-in steps fill it later.
- Q71 (a) An outbound port `inTransaction { ... }` with plain types, used
  by the core where several repositories change together; the fake runs
  the block; a single repository call is its own transaction.
- Q72 (a) Folder "stfu-ok" in the OS application data directory
  (%APPDATA%, $XDG_DATA_HOME or ~/.local/share, ~/Library/Application
  Support), file "stfu.db", both configurable; before migrating a
  non-empty database a consistent copy (VACUUM INTO) goes to
  backups/stfu-<UTC time>-v<schema version>.db; the newest 10 are kept.

## Answers after D2 was blocked
- Q73 (a) PostgreSQL contract and migration tests are ITs (failsafe, mvn
  verify) via Testcontainers against postgres:18-alpine, Testcontainers BOM
  pinned; Docker runs on the dev machine; a new CI job on ubuntu-latest runs
  mvn verify. No skip when Docker is missing.
- Q74 (a) The PostgreSQL password comes from the environment variable
  STFU_DATABASE_PASSWORD or from a password file (path in the config file);
  the config file never holds the password; E2 adds the keyring later.
- Q75 (a) "database.properties" in the stfu-ok app data folder (beside
  stfu.db), an optional Spring config file read at startup; keys
  stfu.database.vendor = sqlite | postgresql (default sqlite),
  stfu.database.postgresql.host (localhost), .port (5432), .name (stfu_ok),
  .user (stfu_ok), .password-file; the same keys work as command-line or
  environment overrides.
- Q76 (a) A failed PostgreSQL connection ends the start (no fallback to
  SQLite) with one German message from the resource bundle naming host,
  port, database and user (never the password) and the kind of problem:
  server unreachable, sign-in refused, database missing, other (with the
  driver's message). No automatic backup before PostgreSQL migrations (README
  points to pg_dump). Pool size 10.

## Answers after D3 was blocked
- Q77 (a) Three settings groups are stored: AutoUploaderSettings,
  UpdaterSettings, PlaylistServiceSettings, each with its own outbound port
  (load gives the defaults until saved; save), global, not account-scoped,
  in app_setting with one key per field (ISO durations, plain text); the
  AutoUploader gets the stored values at startup; editing comes with the F
  views; the bandwidth limit stays in memory (Q36).
- Q78 (a) An invalid stored value gives that field's default and a log
  warning naming the key; unknown keys are ignored and left in the table.
- Q79 (a) A core use case behind a new inbound port exports every account
  to a path the caller gives, with a new permission tag EXPORT_DATA (the
  local desktop caller has it); atomic write (temp file in the target
  folder, then move); the result holds the counts per kind; menu entry and
  file dialog (default name "stfu-ok-export-<UTC time>.json") in an F step.
- Q80 (a) Export content: format version, export time, app version; per
  account the account, templates with every field, watch paths, queue
  entries, archive entries; globally the settings groups of Q77. Never
  tokens, passwords or any resume data; no playlist, category or language
  caches.
- Q81 (a) The core hands plain data types to an outbound port; a new
  module stfu-adapter-export writes them with Jackson 3 (Boot-managed):
  UTF-8, pretty-printed, camelCase keys in a fixed order, instants as
  ISO-8601 UTC text, durations ISO, wall-clock times ISO plus zone id,
  enums by name, nulls written as null. (Owner's answer: "jackson 3"; the
  module of option (a) was confirmed after D3.) Confirmed after D3: a
  template's nextUploadSuggestion has no zone in the domain or database, so
  it is exported as ISO local date-time text without a zone id.
- Q82 (a) The proposals go to docs/analysis/10-import-and-move-proposals.md;
  analysis/08 (1.2, 1.3) and the legacy JSON model classes may be read for
  it; the README keeps a short pointer.

## Answers after E1 was blocked
- Q83 (a) Script sessions use the K2 REPL compiler (experimental `impl`
  API in Kotlin 2.5.0) behind the ScriptPort, in a new module
  stfu-adapter-script on the project's Kotlin version; the adapter tests
  catch breakage on Kotlin updates.
- Q84 (a) Timeout 10 s for each run (preparation script, each code block,
  cleanup script), application property `stfu.scripts.timeout` (at least
  1 s); on timeout the thread is interrupted and left (daemon), and the
  session is spoiled: its later runs give a runtime error "an earlier
  script of this video timed out" without running.
- Q85 (c) Both spellings of the built-in functions: ReadFile, FindNumber,
  RemoveLeadingZeros and readFile, findNumber, removeLeadingZeros, same
  parameters (FindNumber(input, numberToFind = 1)); default imports
  java.io.* and java.nio.file.*; ReadFile reads UTF-8 and drops a BOM,
  gives "" for a missing file, other I/O errors are runtime errors.
- Q86 (b) FindNumber is fixed (deliberate difference, like Q27): digits
  0-9 only, "," or "." count only between two digits, no lone separator;
  "Teil 3, Folge 4" gives "3" then "4".
- Q87 (a) Extra JARs: absolute paths; a relative path is resolved against
  the stfu-ok app data folder (beside stfu.db, Q72); an entry that is not a
  readable JAR is logged (WARNING with template and path) and skipped, the
  rest runs; path, size and modification time of each JAR are part of the
  compile cache key.

## Answers after E2 was blocked
- Q88 (a) java-keyring for Windows (Credential Manager) and macOS
  (Keychain); on Linux an own small Secret Service client on dbus-java
  5.2.2 (session bus, "plain" session; search, create or replace, unlock
  prompt, delete); java-keyring's Linux dependencies excluded, one
  dbus-java version in the app.
- Q89 (a) Outbound port CredentialStore with plain types: save(key,
  secret), load(key) gives the text or null, delete(key), deleteAll(account
  id); a key is an account id or none (global secrets: PostgreSQL password,
  playlist service password) plus a name such as "google-oauth"; secrets
  are opaque text; a fake in the testkit; one contract test for the fake,
  the file fallback and the OS adapter; OS entries under service "stfu-ok",
  account "<account id or global>/<name>"; new module
  stfu-adapter-credentials.
- Q90 (a) Fallback file "credentials.enc" in the stfu-ok app data folder,
  AES-256-GCM, rewritten atomically, POSIX permissions 600 where
  supported; key by HKDF-SHA256 (JDK 25 KDF API) from the OS machine id
  (Linux /etc/machine-id, Windows MachineGuid, macOS IOPlatformUUID) plus
  the OS user name, random salt stored in the file; a file that cannot be
  decrypted is renamed to "credentials.enc.unreadable-<UTC time>", logged
  at WARNING, and the store starts empty.
- Q91 (a) The OS store is probed once at startup (connect and search, no
  write); if unavailable, the file is used for this run, logged at WARNING
  with the reason (never a secret), and the status (OS store, or file
  fallback with the reason) is offered through a query on an inbound port
  for a German notice in the UI (F); message keys now. Reading looks in the
  active store, then in the other one if reachable; an entry found only
  there is moved to the active store; delete removes from both. A refused
  unlock prompt is an error of that call, never a silent fallback.
- Q92 (a) The PostgreSQL password gets a third source after the
  environment variable and the password file: global entry
  "postgresql-password" read through the credential store before the data
  source is built; writing it comes with the first-run UI (F).
- Q93 (a) The OS adapter's contract test is an IT (mvn verify) under the
  service name "stfu-ok-test" that removes its entries; the Linux CI verify
  job starts an unlocked gnome-keyring-daemon inside dbus-run-session; the
  Windows and macOS CI jobs also run verify for this module; locally only
  Linux runs, Windows and macOS are reported as "CI only, not seen".

## Answers after E3 was blocked
- Q94 (a) google-oauth-client 1.39.0: installed-app flow with PKCE,
  LocalServerReceiver, its DataStore implemented on the credential store
  port.
- Q95 (a) The owner's Google Cloud project. Developers supply the desktop
  client through STFU_GOOGLE_CLIENT_ID and STFU_GOOGLE_CLIENT_SECRET or the
  property stfu.google.client-file (the client JSON from the console,
  outside the repository); releases are decided in G; without a client,
  sign-in reports a clear "not configured" error. PKCE is used; the client
  secret is treated like the client id (not confidential in a desktop app).
- Q96 (a) An account is one authorized channel: AccountId = the channel id
  from channels.list(mine) after sign-in; title and region are stored.
  Every further channel needs its own sign-in (confirmed by the owner);
  signing in to a known channel again re-authorizes it. Changes Q2.
- Q97 (changed by the owner) One global Gmail login sends the mail for all
  channels, because brand accounts have no Gmail: a separate, optional
  authorization with the scope gmail.send only, stored as a global
  credential entry ("google-mail"), not tied to a channel. It replaces the
  per-account mail permission of Q70 for sending.
- Q98 (a) The one scope ".../auth/youtube" for a channel sign-in;
  gmail.send for the mail login.
- Q99 (a) E3 also builds the core: an outbound authorization port (start a
  sign-in: authorization URL and local receiver; finish by the receiver or
  a pasted redirect URL, Q4; cancel; sign out with revocation at Google,
  the local token deleted even if revoking fails) and an inbound account
  port (sign in, re-authorize, sign out, list accounts with their state)
  using SingleAccountPolicy, saving the account (Q70) and refreshing its
  playlists after sign-in (Q50); views in F. Network: connect timeout 20 s,
  read timeout 60 s (application properties; E4 tunes uploads);
  java.net.useSystemProxies=true set at startup, -Dhttps.proxyHost/Port
  still override; no proxy login in v1.

## Answers during E3 (test list accepted)
- Q100 (a) The mail sign-in also asks for the basic scopes "openid email"
  and stores the address to show it.
- A1 An account counts as connected for SingleAccountPolicy only while it
  has a stored token; after a sign-out another channel may sign in, the old
  account's data stays.
- A2 One sign-in at a time; a new one cancels the pending attempt.
- A3 No real-API test in E3; the optional, disabled-by-default test of
  spec/05 comes with uploads in E4.
- A4 The mail adapter's documentation moves to the global mail login (Q97)
  when the mail adapter is built.
- A5 The mail token follows the same rules as a channel token (refresh,
  "authorization required", sign-out).
- Q101 (asked during E3; changes Q94) The library's LocalServerReceiver
  ignores "state" and cannot be finished by a pasted address. The adapter
  implements the library's VerificationCodeReceiver itself on the JDK HTTP
  server: bound to 127.0.0.1, checks "state", finishable by a pasted
  address and by cancel. The rest of Q94 stays (PKCE, token storage).

## Answers during E4 (test list accepted)
- B1 E4 is split into E4a (video upload: insert with every field, progress,
  limit, cancel, error mapping, core executor) and E4b (change details with
  the changed-field set, optional real-API test in a Maven profile).
- B2 YouTube's per-channel upload limit (uploadLimitExceeded) is handled
  like the quota: wait for the reset.
- B3 (changed by the owner) "Made for kids" is implemented: a required
  yes/no per template and per video (Template.madeForKids,
  VideoDetails.madeForKids), sent as status.selfDeclaredMadeForKids on
  insert and on change; default "no". A global setting gives the default
  for new templates (default "no"), shown in the options dialog (F3) and
  used when a template is created (F5). Existing templates and queue
  entries get "no" by migration.
- B4 A rejected request (StepOutcome.Rejected, not retried) keeps the
  error code UPLOAD_FAILED; the reason goes only to the log.

## Answers during E5 (test list accepted)
- C1 Google's Java client cannot resume a stored session (MediaHttpUploader
  always starts a new session and keeps the session address private). The
  adapter implements the resumable protocol itself on the library's
  transport, for new and resumed uploads (one code path).
- C2 The resume handle is the session address; the core never looks inside
  it. The adapter uses only an https *.googleapis.com
  /upload/youtube/v3/videos address; anything else ends as SessionExpired
  without a request, so the token never goes elsewhere.
- C3 The handle is reported right after the session starts, with 0 bytes;
  the core stores it but announces no UPLOAD_PROGRESS for 0 bytes, so the
  taskbar stays "indeterminate" (Q54).
- C4 Deliberate differences: an unreadable Range and any other 4xx on the
  status check end as SessionExpired (new session, with notice); the old
  app re-sent from byte 0 on the same session or restarted silently.
- C5 No session age check in the app; the server's answer decides. YouTube
  documents no lifetime; the owner remembers about 24 hours, so the code
  and README treat an expired session after a long wait (for example a
  quota wait) as the normal case: a restart with notice, never a failure.

## Answers during E5b (test list accepted)
- D1 The script adapter waits for a run through an internal RunTimer seam
  (production: Future.get with the timeout). Tests that are not about the
  timeout use a timer without limit; timeout tests let the time run out
  when the script signals it is running. The 1 s minimum moves into the
  primary constructor; behavior unchanged.
- D2 ScriptIT runs with stfu.scripts.timeout=PT5M (a ceiling only); the
  10 s default keeps its own test.

## Answers after E6 was blocked
- Q102 (a) 409 videoAlreadyInPlaylist on add-to-playlist counts as
  success (the video is in the playlist), logged at INFO; other playlist
  errors are rejected steps like any 4xx (B4).
- Q103 (b) Thumbnail check: JPEG or PNG recognized by content (not by
  extension), 4 bytes to 50 MiB; YouTube's own 400 invalidImage and 413
  uploadTooLarge give the same error.
- Q104 (a) A thumbnail that fails the check or that YouTube refuses (also
  403 forbidden) rejects the step without retry with the new error code
  THUMBNAIL_REJECTED (German text from the bundle, reason in the log);
  the job ends with an error like any rejected step. A missing file stays
  a skipped step.
- Q105 (1a, 2a) Previews: JDK ImageIO plus TwelveMonkeys ImageIO (WebP),
  Java2D bicubic scaling, new module stfu-adapter-image behind an outbound
  port with plain types (path, width, height in; PNG bytes or "no image"
  out); the aspect ratio is kept and the image fits into the box with
  transparent margins; a missing or unreadable file gives "no image" and
  the UI or mail shows its own placeholder.
- Q106 (a) Categories and languages like the playlists (Q50): per account,
  replaced as a whole only by a successful refresh (a failure keeps the
  old list and returns an error code); refreshed after sign-in, at start
  for every account and on demand; categories for the channel's region
  (Account.region, "DE" when unknown), only assignable ones; names in the
  app's UI language (now "de"); languages sorted by name; stored in the
  database (account-scoped, not exported); no hard-coded fallback lists.

## Answers after E7 was blocked
- Q107 (a) E7 reads SC15 and follows it; where SC15 and Q108-Q111 differ,
  SC15 wins.
- Q108 Mail texts and layout as proposed: German "du" texts from the
  bundle, the old subjects and HTML layout, every value HTML-escaped,
  description line breaks as <br>, Sichtbarkeit in German, publish time
  dd.MM.yyyy HH:mm in the system zone or "keine Veröffentlichung geplant",
  description cut to 497 characters plus "..." when longer than 500, tags
  joined with ", ", the failed mail names the job error's German text, no
  video link. (1) The greeting uses the channel title read through
  AccountRepository ("Hallo," without a title). (2a) The old closing
  "Vielen Dank, dass du mein Tool benutzt!" and "strohi". (3) Job error
  texts as proposed in Q108 (the F views reuse them).
- Q109 (a) The 192x108 preview from ThumbnailPreviewPort as an inline
  image (multipart/related, Content-ID); "Kein Thumbnail" as text in the
  box without an image.
- Q110 (a) One background thread sends the queued mails in order; the port
  returns Done; failures are logged at WARNING with event and video file,
  never the receiver or a token; no retry; at shutdown at most 30 s of
  waiting, then the number of dropped mails is logged.
- Q111 (a) The Gmail adapter lives in stfu-adapter-youtube next to
  GoogleAuthorization: google-api-services-gmail (users.messages.send,
  raw) plus Jakarta Mail (Angus) only to build the MIME message.
- Q112 (a) (asked during E7) E7 configures file logging into the folder
  "logs" in the stfu-ok app data folder (beside stfu.db), as a Spring Boot
  rolling file; the failed mail names that folder.

## Answers during E8 (test list accepted)
- E1 Windows and macOS show notifications with the AWT TrayIcon
  (displayMessage; macOS Notification Center since JDK 10), Linux through
  D-Bus org.freedesktop.Notifications (dbus-java 5.2.2); otherwise, and in
  a headless JVM, a no-op adapter returns Done and logs the reason once at
  startup. osascript, ControlsFX/dorkbox and native toasts via FFM are
  not used (native toasts need an app identity, later with packaging).
- E2 New module stfu-adapter-desktop for the AWT and D-Bus adapters.
- E3 The tray icon (Windows, macOS) is added at the first notification and
  stays until exit; tooltip "stfu-ok", no menu, no click action; a 16x16
  image drawn in code until packaging brings the app icon.
- E4 The old German titles and texts from the bundle i18n/desktop; a blank
  title gives the file name (the old app showed ''); the failed text
  stays without the reason. D-Bus: app name "stfu-ok", 10 s expiry,
  urgency normal, body escaped only when the server has "body-markup".
- E5 show() returns at once: AWT work on the event thread, D-Bus calls on
  one background thread; failures are logged at WARNING with event and
  video file and never thrown.

## Answer after E9 was blocked
- Q113 (a): E9 builds the real FileSystemPort adapter on java.nio (its
  contract against real temporary directories), an integration test of the
  AutoUploader in polling mode on real temporary directories (large file
  copied slowly, directory deleted or renamed, many files at once) and the
  DirectoryChangeSource contract in the testkit for E10. No polling
  DirectoryChangeSource: polling stays in the core (DEC Q31a-e); E10's
  selection component chooses only among native mechanisms and gives
  Failed so the core polls. E9 is renamed "File system adapter and polling
  on real directories". This overrides spec/07 "one polling adapter".

## Answers during E10 (test list accepted)
- F1 macOS: an own FSEvents binding through the FFM API (CoreServices,
  file events, no defer, watch root, one serial dispatch queue), not
  directory-watcher: its macOS service ignores the dropped-events and
  root-changed flags (no overflow, no unavailable; issue #77), walks or
  hashes the whole tree on register and runs a thread per watch. Must
  rescan and dropped events give overflow, root changed gives unavailable.
- F2 Linux and Windows: the JDK WatchService (verified in the JDK 25
  source: inotify, ReadDirectoryChangesW; macOS only PollingWatchService).
  Linux registers every subdirectory and lists a new one after registering
  it; Windows watches recursively with FILE_TREE (jdk.unsupported).
- F3 A rename of the watched directory (not reported by the JDK) is seen
  through a non-recursive watch on its parent; no parent: the safety
  rescan finds it; a renamed ancestor on Linux too. On Windows the watches
  block renaming the parent and grandparent during a run (README).
- F4 Selection by OS (Linux inotify, Windows ReadDirectoryChangesW, macOS
  FSEvents, else Failed); a JDK watch service that is not the expected
  native one gives Failed; any registration error gives Failed with the
  reason, never an exception to the core.
- F5 A subdirectory that cannot be watched later (watch limit) is logged
  at WARNING and reported as unavailable; the core's new watch then fails
  and it polls.
- F6 One watch service and one daemon thread per source (Linux, Windows);
  listener calls only through an injected executor (the core executor);
  nothing after cancel, not even calls already handed to the executor;
  close at shutdown ends the thread and releases native handles.
- F7 Package ink.stroh.stfuok.adapter.filesystem.watch in
  stfu-adapter-filesystem; the production DirectoryChangeSource bean is
  wired with the core executor.
- F8 E10 is not split.

## Answers during E11 (test list accepted)
- G1 The taskbar adapters live in stfu-adapter-desktop; a production
  TaskbarProgressPort bean is wired (the test fake stays @Primary).
- G2 Windows: window-level java.awt.Taskbar progress value and state on the
  AWT event thread; the Swing host window is attached in F1; until then the
  last value and state are kept and applied on attach; NONE and clear give
  OFF, the other states map 1:1.
- G3 macOS: java.awt.Taskbar dock progress value (no states); NONE and clear
  hide it (-1); the other states keep the value. Workaround for
  JDK-8300037 (open, P4): the icon image is read and set again once before
  the first progress; checked in the packaged build (G3).
- G4 Linux: own signal com.canonical.Unity.LauncherEntry.Update(app_uri,
  properties) on dbus-java from /ink/stroh/stfuok/launcher; app_uri
  "application://" plus property stfu.taskbar.desktop-file (default
  stfu-ok.desktop, installed by G2); NONE and clear send progress-visible
  false and urgent false, ERROR urgent true, indeterminate shows the current
  value; own session bus connection, no bus gives no-op. java.awt.Taskbar
  works on Linux only with XDG_CURRENT_DESKTOP=Unity and libunity.
- G5 Selection once at startup: a run mode other than DESKTOP or a headless
  JVM gives no-op without touching AWT; Windows needs window progress,
  macOS dock progress, Linux a session bus; else no-op; logged once.
- G6 Never throw: AWT calls on the event thread, D-Bus signals on one
  background thread; values clamped to 0..1, NaN as 0; a failure is logged
  at WARNING once until a call works again.
- G7 TaskbarProgressContract in the testkit (any values, all states, clear;
  never throws, also with the feature missing or failing) for every adapter
  and the no-op.
- G8 Manual checklist in the README for packaged builds on Windows, macOS,
  KDE Plasma and GNOME with and without a dock extension, including
  StartupWMClass in the .desktop file.

## Answers during E12 (test list accepted)
- H1 New module stfu-adapter-system (end actions, process watcher) on the
  app's dbus-java; also for headless modes.
- H2 Close the program: the adapter runs an exit hook of the app layer on
  a new thread (close the Spring context, then exit the JVM) and returns
  Done at once.
- H3 Windows shutdown: %SystemRoot%\System32\shutdown.exe /s /t 0 without
  /f (programs with unsaved work may refuse; the old /t 60 implied /f,
  deliberate difference); non-zero exit gives Failed with the error output.
- H4 macOS shutdown: /usr/bin/osascript -e 'tell application "System
  Events" to shut down' (no root; macOS asks for the Automation permission
  once; refused gives Failed); the packaged app needs
  NSAppleEventsUsageDescription (G3).
- H5 Linux shutdown: logind on the system bus, CanPowerOff first, only
  "yes" calls PowerOff(false) (never a password prompt); challenge, no, na
  or no bus give Failed.
- H6 Mechanism chosen once at startup by OS; a missing program, no system
  bus or another OS gives the no-op adapter, which reports Failed and never
  shuts down; adapters never throw.
- H7 Process watcher on ProcessHandle: processes of the current user the
  app can read, without the app (Windows: user after the backslash,
  ignoring case); name = command file name, description = full command
  path (deliberate difference: no Windows file description); AlreadyEnded
  for a gone process, else onExit, the listener once on the core executor,
  never after cancel.
- H8 EndActionPort and ProcessWatcherPort beans wired (fakes @Primary in
  tests); README per-OS notes and manual checklist.

## Answers after E12b was blocked (owner request: two more end actions)
- Q114 (a) "Run script" runs an OS script file (.bat, .cmd, .ps1 on
  Windows; .sh, .command or any executable file on macOS and Linux), not
  a Kotlin script.
- Q115 (a) The command line runs through the OS shell (Windows `cmd.exe
  /c`, macOS and Linux `/bin/sh -c`).
- Q116 (a) Script by type: Windows .bat/.cmd through cmd.exe, .ps1
  through powershell -NoProfile -ExecutionPolicy Bypass -File, other types
  fail with a clear reason; macOS and Linux run the file directly when it
  is executable, else through /bin/sh. Owner: both the command line and
  the script run in the user's home folder.
- Q117 (a) Started at once when the run ends; the app does not wait;
  exit code and the last 20 lines of output are logged when it ends
  (non-zero at WARNING); a command still running when the app closes keeps
  running.
- Q118 Owner: "probably it will become a setting in the app settings":
  the command line, the script path and their close-the-app options are
  stored settings (edited in the app settings, F); the end action itself
  is still chosen per run (Q47d).
- Q119 (a) The command learns nothing about the run; a very basic
  feature for now.
- Q120 (a) An empty command line or a script path that is no readable
  file refuses the start with a German error (END_COMMAND_MISSING,
  END_SCRIPT_MISSING); a script that vanished by the end fails then and is
  logged. Both actions work in every run mode; output only in the log.
- Q121 (owner's requirement, (a)) Both actions have the option "close the
  app when it starts": the app starts the command, then closes like
  "close the program"; the command keeps running; its output goes to
  end-action-<UTC time>.log in the "logs" folder (Q112), whose name is
  logged at the start.

## Answers during E12b (test list accepted)
- I1 New end actions RUN_COMMAND and RUN_SCRIPT; EndActionPort gets
  run(command, closeApp) with a command line or a script path (plain types).
- I2 New stored settings group EndActionSettings (command line, close the
  app for it, script path, close the app for it) like Q77/Q78, also in the
  export; the chosen end action is not stored (owner: only the script
  paths and configuration). No editing port yet (F).
- I3 The values are read and checked at the start of a run and used at its
  end; a change during the run counts from the next run.
- I4 END_COMMAND_MISSING and END_SCRIPT_MISSING refuse the start; message
  keys now, German texts with the UI bundle (F).
- I5 Command line through cmd.exe /c or /bin/sh -c; scripts by type (DEC
  Q116); both in the home folder; input from the null device.
- I6 Without closing: started counts as Done; at the end exit code and the
  last 20 output lines are logged (INFO for 0, else WARNING).
- I7 With closing: output to logs/end-action-<UTC time>.log (name logged),
  then the app closes like "close the program"; a failed start keeps the
  app open and is logged.
- I8 In stfu-adapter-system with injected OS name, home and logs folder;
  the app passes logging.file.path.

## Answers after E13 was blocked (all recommendations accepted)
- Q122 (a) E13 is split: E13a now (release source, download,
  verification, per-OS installer adapters and helper scripts against fakes
  and temporary folders, README checklist); E13b after G3 verifies the
  whole update in the packaged builds on all three OSs.
- Q123 (a) Ed25519 with the JDK (no dependency): SHA256SUMS lists the
  SHA-256 of every asset, SHA256SUMS.sig is the raw Ed25519 signature over
  it (Base64), signed by the release workflow with the private key from a
  GitHub secret; the app checks the signature first, then the checksum.
- Q124 (a) The owner creates the key pair (README gives the openssl
  commands); only the public key is committed, as a resource of the
  Updater adapter; the private key is a GitHub Actions secret. Without a
  committed public key every release is "notify only". Tests generate a
  test key pair.
- Q125 (a) Assets stfu-ok-<version>-<os>-<arch>.<ext> (windows, macos,
  linux; x64, aarch64) plus SHA256SUMS and SHA256SUMS.sig; release notes
  as release-notes-<language>.html, the release body is ignored; missing
  asset or checksum files: "notify only" with the release page.
- Q126 (a) Public GitHub REST API without sign-in, JDK HttpClient with
  the system proxy and the timeouts of Q99; property
  stfu.updater.repository, default strohitv/stfu-ok; errors are a failed
  check (logged only).
- Q127 (a) Windows: per-user .msi (jpackage --win-per-user-install, fixed
  upgrade UUID); a PowerShell helper in the temp folder, started detached,
  waits for the app's process id, runs msiexec /i <file> /passive, then
  starts the app; msiexec rolls back by itself.
- Q128 (a) macOS: .zip of stfu-ok.app; a shell helper, started detached,
  waits for the process id, renames the bundle to stfu-ok.app.old, unpacks
  with ditto -x -k, removes the quarantine attribute, starts the new app,
  deletes the backup on success, restores it on failure; an unwritable
  bundle folder gives "install failed" with a hint. Signing and
  notarization stay with G3.
- Q129 (a) Downloads in "updates" in the app data folder; one at a time;
  deleted after a failed verification and by the helper after a
  successful install; leftovers older than 7 days are deleted at start.
- Q130 (a) The helper starts the new version (release notes through the
  stored last started version, Q65); a failed install starts the old
  version again and writes logs/updater-<UTC time>.log.
- No Flatpak (owner, 2026-12-13): it would limit wait-for-programs, the
  command line and script end actions and native directory watching.
  Linux packaging stays as in spec/13 (.desktop file, jpackage package).

## Answers during E13a (test list accepted)
- Q131 (owner, 2026-12-13) Linux gets a .deb and an .rpm package (G2,
  jpackage, installed to /opt/stfu-ok with the .desktop file). The Updater
  stays "notify only" on Linux, but links straight to the package that
  matches the system (deb or rpm from /etc/os-release) instead of the
  release page; the user installs it with the package tool.
- J1 The install no longer blocks the core thread: install answers
  DOWNLOADING at once; download and verification run in the adapters on a
  background thread and report on the core executor (like Q33d); then the
  core goes on as before (now, after the uploads, hand-over) and announces
  the outcome with events.
- J2 The release source lists the addresses of the release notes; the
  check fetches only the notes of the offered release; a failed fetch
  gives no notes and is logged.
- J3 A build not started by the packaged launcher (no jpackage.app-path)
  shows every release as a link only; Linux always does (Q10, Q131).
- J4 New module stfu-adapter-updater (JDK HttpClient, Jackson 3);
  User-Agent "stfu-ok-updater", never signed in.
- J5 The installed release notes come from the resource
  release-notes/release-notes-<lang>.html; none yet (the owner writes
  them), so none are shown.
- J6 Helper scripts update-windows.ps1 and update-macos.sh are resources,
  written to the updates folder and started detached; the programs they
  call are parameters, so tests pass stand-ins.
- J7 The helper always writes logs/updater-<UTC time>.log.
- J8 Downloads older than 7 days are deleted at start (Q129).

## Answers after F1 was blocked (all recommendations accepted)
- Q132 (a) OpenJFX, the newest stable version (27.0.1.1 now; it needs
  JDK 25 and has the headless glass platform used by the tests).
- Q133 (a) New inbound adapter module stfu-adapter-ui.
- Q134 (a) In run mode DESKTOP the main window (JFrame with one JFXPanel)
  opens when the context is ready; stfu.ui.enabled (default true, false in
  the existing ITs); closing the main window closes the app (owner
  confirmed) through ApplicationExit; title and empty content area only.
- Q135 (a) One UI bundle i18n/messages, German base, no-fallback Control;
  F1 adds German texts for every message key the core defines.
- Q136 (a) The other adapter bundles stay; the quality checks cover every
  bundle under i18n/.
- Q137 (a) One UiLanguage bean fixed to "de" (replaces UI_LANGUAGE);
  storing the choice and a language selection come with a second language
  (line in F3); a change needs a restart; live switching only explained.
- Q138 (a) Swing host logic unit tested through a seam, plus SwingHostIT
  with the real window, under xvfb-run on Linux CI.

## Owner requests after F1 (2026-12-13)
- K1 The main window title is "Strohis Toolset For Uploads - On Kotlin"
  (key main.title).
- K2 New step F1b: the app must start outside the tests. F1 found no
  production SchedulerPort adapter, and PathRules comes only from the test
  fakes (fixed to Linux).

## Answers during F1b (test list accepted)
- L1 CoreExecutorScheduler in stfu-adapter-system: one daemon timer thread
  "stfu-scheduler" hands every due task to the core executor (Q31h); a
  task cancelled while it waits there does not run; after close nothing
  runs and scheduling is ignored; a rejected hand-over is logged once.
- L2 SchedulerContract in the testkit for the fake and the adapter (order
  by due time, equal delays in scheduling order, cancel, nested tasks).
- L3 PathRules from the OS name: Windows, macOS, anything else Linux rules.
- L4 ProductionStartupIT starts the context without the test fakes; the
  fakes for scheduler and path rules become @Primary.

## Answers after F2 was blocked (all recommendations accepted)
- Q139 (a) QueuePort.thumbnail(caller, entryId, width, height): PNG
  preview of the entry's thumbnail through ThumbnailPreviewPort (READ) or
  null; the UI loads it on a worker, caches per entry and thumbnail path
  (at most 200), placeholder "Kein Thumbnail" from the bundle.
- Q140 (a) QueueEntryView gets `commands`, the QueueCommands the entry
  accepts now.
- Q141 (a) Menu: Starten = RETRY, Pausieren = PAUSE, Fortsetzen =
  CONTINUE, Überspringen = SKIP / UNSKIP, Zurücksetzen = RESET, Abbrechen
  = CANCEL, Aus der Liste entfernen = remove; a refusal or conflict
  reloads the entry and shows the German error; "Details bearbeiten"
  with W5 later.
- Q142 (a) New step F2b: queue position, QueuePort.move, the two menu
  items; F2 has no move items.
- Q143 (a) New event UPLOAD_STEP_STARTED (entity queueEntry, data
  "step"); QueueEntryView gets `retryAt` for BROKE and QUOTA_REACHED; the
  view model formats step, percent, time used, time left and the wait.
- Q144 (a) main.fxml gets a TabPane with the tab "Warteschlange" holding
  only the queue list; subscribe, then read all pages, then follow the
  queue events on the JavaFX thread; state colors as CSS style classes.

## Answers during F2 (test list accepted)
- M1 QueueEntryView also gets `error`; QueuePort.entry(caller, entryId)
  reads one entry (for the reload of Q141).
- M2 retryAt is stored with the entry (migration V5, SQLite and
  PostgreSQL).
- M3 German status, step, error and notice texts written in F2, reviewed
  by the owner in the diff.
- M4 State colors as CSS classes: running light blue, successful light
  green, error light red, paused, broke and quota light yellow, canceled
  grey.

## Answers during F2b (test list accepted)
- N1 The order is a stored position per entry (migration V6, SQLite and
  PostgreSQL, filled with the id); a new entry and one moved back from
  the archive go to the end.
- N2 QueueRepository gets neighbour(id, up) and swapOrder(a, b) (one
  transaction, both versions + 1).
- N3 QueuePort.move(caller, MoveQueueEntry(entryId, expectedVersion,
  UP / DOWN)), permission CONTROL_QUEUE; the first entry up or the last
  down gives QUEUE_ENTRY_AT_END (INVALID_INPUT, one German key with the
  direction as parameter).
- N4 QueueEntryView gets `position`; both moved entries publish
  QUEUE_ENTRY_CHANGED; the UI keeps its list sorted by position.
- N5 The UI offers "Nach oben schieben" except on the first item and
  "Nach unten schieben" except on the last; the core still refuses.
- N6 (replaces the error of N3) Two error codes without parameters, both
  INVALID_INPUT: QUEUE_ENTRY_AT_START "Der Eintrag steht schon ganz
  oben." and QUEUE_ENTRY_AT_END "Der Eintrag steht schon ganz unten."
  (MessageFormat cannot pick a word from a string parameter).

## Answers after F3 was blocked (all recommendations accepted)
- Q145 (a) F3 is split into F3a account views, F3b settings view and F3c
  speed limit controls, each with "Gate: test list".
- Q146 (a) Menu bar: "Datei" > "Einstellungen...", "Beenden";
  "Verwalten" > "Youtube-Account" > "Anmelden mit Google", "Verbindung
  lösen"; "Verwalten" > "Mailversand" > "Anmelden mit Google", "Abmelden";
  enabled as in the old app; the other menus come with their steps.
- Q147 (a) One modal sign-in dialog for both kinds: old explanation,
  read-only address, "Im Browser öffnen", a field "Adresse aus dem Browser
  einfügen" with "Übernehmen" (finishSignIn), "Abbrechen" (cancelSignIn);
  it closes on the success event and shows the German error on
  SIGN_IN_FAILED.
- Q148 (a) Status bar: "Youtube:" with the channel title as a link to
  https://www.youtube.com/channel/<channelId>, "nicht angemeldet" without
  a channel, "Mailversand: <address>" with a mail login; the view model
  carries the account's display name.
- Q149 (b) New inbound SettingsPort (settings READ, saveSettings
  CHANGE_CONFIGURATION); a value below its minimum gives INVALID_SETTING
  (field and minimum); the AutoUploader reads the stored settings when it
  starts, so no app restart is needed.
- Q150 (a) The "made for kids" default is one installation-wide value in
  app_setting, default "no", through the SettingsPort.
- Q151 (a) Modal dialog "Einstellungen" with the groups
  "Ordnerüberwachung" and "Templates", spinners with the domain minimums,
  "Speichern" / "Abbrechen"; misses for polling and miss window hidden;
  German texts reviewed by the owner in the diff.
- Q152 (a) Speed limit controls in the queue tab under the list as in the
  old app, applied at once.
- Q153 (a) The language selection moves to a new step F13 that waits for
  a second language.

## Answers during F3a (test list accepted)
- O1 AccountModel in the UI adapter: subscribe, read the accounts, read
  again on every account or mail event; status bar texts, menu enabling,
  sign-out of channel and mail.
- O2 A stored but unauthorized channel shows "Youtube: <title> (Anmeldung
  erforderlich)"; channel sign-in enabled, "Verbindung lösen" disabled.
- O3 SignInModel per dialog: closes on the matching success event; on
  SIGN_IN_FAILED it closes and shows the German error in a warning
  dialog; nothing after the user cancelled; a refused start shows the
  error instead of the dialog.
- O4 Information dialogs as in the old app after channel sign-in and
  sign-out (MainForm.cs:277, :592), no confirmation before sign-out; new
  texts for mail sign-in and sign-out.
- O5 Opening the browser is a UI-local seam (java.awt.Desktop.browse off
  the JavaFX thread); on failure the address stays to copy, with a hint.
- O6 The sign-in dialog is a WINDOW_MODAL JavaFX Stage owned by the main
  view's window, from sign-in.fxml.
- O7 "Datei" has only "Beenden" in F3a; "Einstellungen..." comes with F3b.

## Answers during F3b (test list accepted)
- P1 Inbound SettingsPort: settings (READ) and saveSettings
  (CHANGE_CONFIGURATION) with polling interval, safety rescan interval
  (null = off), stability period, ignored files and the made-for-kids
  default; missesForPolling and missWindow are kept as stored.
- P2 INVALID_SETTING (INVALID_INPUT) with the field name and the minimum
  in whole seconds; nothing is saved; the first failing field (polling,
  safety rescan, stability) is reported; the UI puts the German field
  label into {0}.
- P3 New settings group TemplateSettings(madeForKidsDefault = false) with
  TemplateSettingsRepository, app_setting key
  "templates.madeForKidsDefault", in the JSON export like I2; F5 uses it.
- P4 The AutoUploader reads the stored settings at each run start; a save
  during a run counts from the next start; "mark all as uploaded" reads
  the stored ignore list when called; miss counters stay across runs.
- P5 No event on save.
- P6 Dialog "Einstellungen" (settings.fxml, WINDOW_MODAL) from "Datei" >
  "Einstellungen..." above "Beenden"; groups "Ordnerüberwachung" and
  "Templates"; spinners with the domain minimums and no maximum besides
  the Int range; the rescan spinner in minutes, rounded up, disabled
  while the rescan is off.
- P7 SettingsModel per dialog: read on open, save closes on success or
  shows the German error and stays open; cancel saves nothing; a failed
  read shows the error instead of the dialog.

## Answers after F4 was blocked (owner: no split, everything else accepted)
- Q154 (b) F4 stays one step, with "Gate: test list".
- Q155 (a) WatchPathPort gets update (every WatchPath field, its
  recursive and hidden rules), remove and removeAll, all
  CHANGE_CONFIGURATION; WatchPathView gets the move target; no version,
  last write wins; events WATCH_PATH_CHANGED and WATCH_PATH_REMOVED.
- Q156 (a) Add and update refuse (INVALID_INPUT, German texts) a blank or
  relative directory (WATCH_PATH_INVALID), a directory the account already
  watches under the case rule of Q26 (WATCH_PATH_DUPLICATE), "move after
  upload" with a blank or relative target (MOVE_TARGET_MISSING) and a
  template that is not the account's (TEMPLATE_NOT_FOUND); an empty filter
  is allowed; existence is not checked (Q31d). Deliberate difference to
  the old silent refusal.
- Q157 (a) A stored position per entry like N1 (migration for SQLite and
  PostgreSQL, filled with the id, new entries at the end); move(caller, id,
  UP | DOWN) with WATCH_PATH_AT_START and WATCH_PATH_AT_END like N6.
- Q158 (a) Changes count from the next run start (like P4); the view says
  so while a run is active.
- Q159 (a) Last detected file: per directory the file most recently queued
  by the AutoUploader from it, with the time, stored on the watch path
  (migration), kept across restarts; announced with WATCH_PATH_CHANGED.
- Q160 (a) A minimal inbound TemplatePort now: list(caller, accountId)
  (READ) gives id and name in the account's order; F5 extends it.
- Q161 (a) Main window tab "Zu überwachende Pfade" with a read-only
  ListView of the fx:root component WatchPathItem (directory, filter,
  template, Unterverzeichnisse, Versteckte, Inaktiv, Verschieben, mode,
  last detected file; updated by events) and a modal dialog "Pfade
  bearbeiten" from "Verwalten" > "Pfade..." (only with a connected
  channel): list with "+" "↑" "↓" "-" "x", edit box (path + "Pfad wählen",
  Dateifilter, Template, Inaktiv, Unterverzeichnisse, Versteckte Ordner,
  Reihenfolge, Nach Upload verschieben + Zielordner wählen), "Alle Videos
  als hochgeladen markieren" with the old info text, "Speichern" /
  "Abbrechen"; "x" asks first (deliberate difference).
- Q162 (a) Mode texts "Native Überwachung", "Regelmäßige Abfrage", "Nicht
  erreichbar", and "Nicht überwacht" for an inactive directory or while no
  run is active; reviewed by the owner in the diff.
- Q163 (a) The views show and edit the paths of the connected channel
  (SingleAccountPolicy); without one the tab shows "nicht angemeldet" and
  the menu entry is disabled.

## Answers during F4 preparation (owner)
- Q164 (a) A path may use the empty default template: a migration makes
  watch_path.template_id nullable on both vendors (NULL = empty default
  template; the core keeps TemplateId 0); "+" adds a path with it; the
  template combo lists "Leeres Standardtemplate" first, then the
  account's templates.
- Q165 (a) The last detected file is not exported (run-time state, like
  the caches and resume data).

## Answers after F5 was blocked (owner: no split, recycle bin, everything else accepted)
- Q166 (b) F5 stays one step, with "Gate: test list".
- Q167 (a) TemplatePort: template(id) READ; create(account, name) with the
  defaults and the stored "made for kids" default (B3, P3); update (every
  field except scripts, extra JARs and the next upload suggestion,
  CHANGE_CONFIGURATION); updateScripts (preparation, cleanup, extra JARs,
  EDIT_SCRIPTS); duplicate (all fields and planned videos, name "<name>
  (Kopie)", no next upload suggestion); remove; move up/down with a stored
  position like Q157; no version, last write wins; events TEMPLATE_ADDED,
  TEMPLATE_CHANGED, TEMPLATE_REMOVED.
- Q168 replaced by the owner: a removed template goes to a recycle bin,
  like the Windows recycle bin; it is kept with a flag and every reference
  to it stays. The flag is part of F5; managing the recycle bin (UI) is a
  later F step (F14). Details: Q175-Q180.
- Q169 (a) Saving checks the structure of title, description, tags and
  thumbnail path and refuses with INVALID_TEMPLATE naming the fields; code
  is not compiled. A compile check or a test run may come later.
- Q170 (a) Planned videos as in the old app (analysis/06 1.4).
- Q171 (a) The window like the old W6 ("Templates bearbeiten" from
  "Verwalten" > "Templates...", only with a connected channel) with the
  tabs "Allgemein", "Sonstiges", "Videos planen" and, in expert mode,
  "Kotlin-Scripting"; "Veröffentlichung" with F6, "Playlists" and
  "Benachrichtigungen" with F7; unsaved changes ask before switching or
  closing; the old German texts, "C#" replaced by "Kotlin".
- Q172 (a) RichTextFX 0.11.7 CodeArea with own regex-based Kotlin
  highlighting and line numbers; license, JavaFX 27 and jlink use are
  checked in the step, which stops and asks if a check fails.
- Q173 (b) Extra JARs per template now (one path per line, empty lines and
  "//" lines ignored, "JAR hinzufügen..." appends a line); the global list
  in a later step.
- Q174 (a) Reference tabs with German texts from the UI bundle.

## Answers on the template recycle bin (owner: all accepted, deletion option)
- Q175 (a) Removing moves a template to the recycle bin; F14 offers
  "Wiederherstellen" and "Endgültig löschen" (really deletes: its paths
  switch to the empty default template, queue and archive entries lose the
  reference); nothing is emptied automatically. Templates are not hidden
  forever.
- Q176 (a) A path whose template is in the bin keeps the reference; the
  AutoUploader and the add-videos dialog treat it like the empty default
  template until it is restored; the paths views show "<name> (im
  Papierkorb)".
- Q177 (a) Queued videos of a binned template stay unchanged; after a
  restart their script session is recreated from it (cleanup still runs).
- Q178 (a) Lists, the template window and the paths dialog's template
  choice show only templates not in the bin; template(id) still reads a
  binned one; update, updateScripts, duplicate and move refuse it with
  TEMPLATE_NOT_FOUND; "x" moves all of the account's templates to the bin.
- Q179 (a) Column removed_at (epoch milliseconds, NULL = not in the bin),
  migrations for both vendors; the position is kept for a restore.
- Q180 (a) Binned templates are exported with "removedAt".

## Answers after the macOS CI failure (owner, after F3b)
- R1 The main window opens at 1024 x 720, but never larger than the usable
  area (without menu bar, Dock or taskbar) of the screen it opens on; the
  app limits width and height itself. SwingHostIT expects the requested
  size limited by that area (macOS CI showed 1024 x 677).

## Answers after the flaky SwingHostIT (owner, after F3c)
- R2 On X11 (here XWayland under KWin) Java guesses the frame border of its
  first window (5, 25, 5, 5) before the window manager tells the real one
  (0, 28, 0, 0); depending on timing the window keeps the guessed content
  size, so 800 x 600 became 790 x 598. A unit test checks the requested
  size exactly (R1); SwingHostIT only checks that the window fits inside
  the usable area.

## Owner decision after F4
- R3 Installed releases get the Google desktop client from the GitHub
  Actions release workflow (a repository secret built into the package);
  users never handle a client file. Built in phase G; until then
  developers pass it as in Q95.

## Owner decision on CI (2026-12-17)
- R4 Every branch (step, fix or other) is pushed when its work is done;
  Opus waits for its CI run, fixes failures on the branch (one rerun for
  external glitches, at most three fix attempts, then asks) and merges
  into main without squashing only when every job is green. Main and tags
  are not pushed (the owner pushes them). Replaces "Opus never pushes".

## Answers during F3c (test list accepted)
- S1 The speed limit row is its own view speed-limit.fxml (SpeedLimitController,
  SpeedLimitModel), included in queue.fxml under the list; QueueController
  stays as it is (F9 adds the other run controls).
- S2 No event for limit changes; the view reads the limit once at start.
- S3 As in the old app (MainForm.cs:739, :1159; Designer.cs:620): a number
  1..99999, units kByte/s, MByte/s, GByte/s, TByte/s (factor 1000 per unit,
  decimal), number and unit enabled while the checkbox is off, every change
  set at once. A limit is shown in the largest unit giving a whole number
  1..99999, else in kByte/s rounded up within 1..99999.
- S4 German texts of the old app, reviewed by the owner in the diff.

## Answers during F4 (test list accepted)
- T1 PathRules.isAbsolute: Windows a drive letter with a separator or a
  UNC path (two leading separators); macOS and Linux a leading "/".
  Directories and move targets are stored as given (not trimmed).
- T2 The last detected file belongs to the directory whose scan or event
  found it (not the one whose template was selected); time from the clock.
- T3 Update applies recursive first, then hidden (hidden on turns
  recursive on), as the WatchPath rules and the old dialog do.
- T4 TemplatePort.list gives the stored templates only; the UI puts
  "Leeres Standardtemplate" (TemplateId 0) first.
- T5 New German texts reviewed by the owner in the diff: "Zuletzt
  gefunden: <file name> am dd.MM.yyyy um HH:mm" / "Noch kein Video
  gefunden", the run notice "Änderungen gelten ab dem nächsten Start des
  AutoUploaders.", the confirmation "Sollen wirklich alle Pfade gelöscht
  werden?", the error texts; the old dialog's labels, the 8 search orders
  and its "mark all" info text.
- T6 The dialog works like the old one: one entry is edited with
  "Speichern" / "Abbrechen"; "+" adds at once after the directory chooser;
  "-" removes without asking, "x" asks.
- T7 The directory chooser is a UI-local seam (JavaFX DirectoryChooser).
- T8 Removing a path leaves queued videos as they are (they keep their
  template and move target, Q43).

## Answers after F6 was blocked (owner: no split, everything else accepted)
- Q181 (b) F6 stays one step, with "Gate: test list".
- Q182 (a) New TemplatePort operation setNextUploadSuggestion(id, local
  date-time or null), CHANGE_CONFIGURATION, event TEMPLATE_CHANGED,
  binned templates refused (Q178); the window sends it with "Speichern"
  only when the user changed the field.
- Q183 (a) "Sichtbarkeit" moves with "Video geplant veröffentlichen" to
  the new tab "Veröffentlichung" (old W6); the checkbox is enabled only
  for "Privat", other values untick it.
- Q184 (a) An fx:root component DateTimeField (DatePicker plus hour and
  minute spinners) for both views; no new dependency.
- Q185 (a) F6 builds the start-times dialog and its model, returning the
  choices (ignored paths, start options per path, defaults); F9 adds the
  split button, opens it and passes the choices with end action and
  programs to startAutoUploader.
- Q186 (a) The old global-row rule: a path is "not set" when it is not
  ignored, not private and has no start date; a global "ignore" becomes
  ignoredThisTime for each "not set" path, the rest goes into
  defaultStartOptions.
- Q187 (a) The dialog shows the active paths of every account; rows carry
  the channel title when more than one account has rows.
- Q188 (a) The old German texts (W6 "Veröffentlichung", W9, C5), reviewed
  by the owner in the diff.

## Answers after F7 was blocked (owner: all recommendations accepted)
- Q189 (a) F7 stays one step, with "Gate: test list".
- Q190 (a) Tab "Playlists" as in the old W6: "Nach Upload in Playlist
  einfügen:" and a combo of the connected channel's cached playlist titles
  in YouTube's order, enabled only while ticked; no playlist service group
  (Q52).
- Q191 (a) A stored playlist missing from the cache shows as an extra first
  entry "Unbekannte Playlist (<id>)", selected and kept on save until the
  user picks another (deliberate difference to the old silent switch).
- Q192 (a) Ticked without a playlist is allowed (no playlist step target);
  the tab shows "Keine Playlists geladen" under the combo.
- Q193 (a) The old W11 "Playlists verwalten" in F7: a modal dialog from
  "Verwalten" > "Playlists..." (only with a channel) with the explanation,
  the list (Titel, Id, Erstelldatum) and "Playlists aktualisieren!"; a
  refresh error shows its German text; the template tab reads the cache
  again after a refresh.
- Q194 (a) Tab "Benachrichtigungen" in the old layout (four events x
  desktop and mail, "E-Mail-Empfänger:"); the mail parts are disabled
  without the global mail login (Q97), with the new hint "Wenn du mit dem
  Uploader Mails verschicken möchtest, melde dich unter Verwalten >
  Mailversand > Anmelden mit Google an."; stored mail flags stay.
- Q195 (a) No check of the mail receiver, as in the old app.
- Q196 (a) NotificationSettingsEditor and PlaylistTargetEditor as fx:root
  components with their own small view models, used by the template window
  now and by the add-videos and edit-video dialogs later.
- Q197 (a) The old German texts plus the new texts of Q191, Q192 and Q194,
  reviewed by the owner in the diff.

## Answers after F8 was blocked (owner, test list accepted with the answers)
- Q198 (a) F8 is the archive tab "Videos, die nicht hochgeladen werden
  sollen" in the main window; the test list is accepted.
- Q199 The title is stored: archiving a successful upload keeps the video's
  title on the archive entry (core, both databases' migrations, export).
  The column "Video" shows the title, or the file name when there is none
  (hand-added files, marked as uploaded). Overrides Q24d.
- Q200 (a) Only the connected channel's entries; without a channel the
  "nicht angemeldet" hint and disabled buttons.
- Q201 (b) A page control in the tab (previous/next and the page shown).
- Q202 (b) Extra column "Archiviert am" (archivedAt, local time).
- Q203 Every selected entry is handled; failed entries are skipped and
  listed in one message box afterwards; no confirmation before.
- Q204 (a) The old texts, reviewed by the owner in the diff.

## Answers after F9 was blocked (owner: all accepted, split start/stop, design left to Opus)
- Q205-Q214 (a), with one change by the owner: the AutoUploader and the
  queue get their own start and stop buttons, plus a third button that
  starts or stops both. Opus designed it (U1-U6), the owner reviews the
  result.
- U1 New RunState WATCHING: the AutoUploader watches while the queue is
  stopped (found videos are queued, nothing uploads, the run cannot end).
- U2 StartAutoUploader.startQueue (default true, the old behavior): false
  starts only the watching (WATCHING), or AUTO_UPLOADER when the queue
  already runs. startQueue in WATCHING gives AUTO_UPLOADER.
- U3 New RunControlPort.stopAutoUploader: AUTO_UPLOADER -> QUEUE_ONLY (end
  action kept), WATCHING -> STOPPED, else nothing. New stopQueue:
  AUTO_UPLOADER -> WATCHING (jobs interrupted, program watches end),
  QUEUE_ONLY and FINISHING -> STOPPED, else nothing.
- U4 Group "Automatischer Videoupload": state text, buttons "AutoUploader
  starten" and "Erweitert..." (owner: its own button, opens the
  start-times dialog and starts like "AutoUploader starten" with its
  choices), both enabled in STOPPED and QUEUE_ONLY with a channel,
  "AutoUploader stoppen" in AUTO_UPLOADER and WATCHING. Queue: state text, "Warteschlange
  starten" in STOPPED and WATCHING with a channel, split button
  "Warteschlange stoppen" (menu "Nach dem aktuellen Upload beenden" while
  the queue uploads) in QUEUE_ONLY, AUTO_UPLOADER and FINISHING.
- U5 Third button above both groups: "Alles stoppen" in AUTO_UPLOADER and
  FINISHING (stop), otherwise "Alles starten", which starts what is not
  running (STOPPED: AutoUploader with queue; WATCHING: the queue;
  QUEUE_ONLY: the AutoUploader); disabled without a channel unless it
  stops.
- U6 changeEndAction (Q208) works while the queue uploads (QUEUE_ONLY,
  AUTO_UPLOADER); in other states it is refused with COMMAND_NOT_ALLOWED.

## Answers during F9b (test list accepted)
- V1 The settings dialog edits the four end action settings with one
  "Speichern" through SettingsPort; no check on saving (Q120, I3, I4).
- V2 Group "Aktion am Ende": "Befehlszeile:", "Programm schließen, wenn der
  Befehl startet", "Skript:" with "..." (file chooser "Skript wählen", all
  files), "Programm schließen, wenn das Skript startet".
- V3 "Am Ende:" lists all five end actions.
- V4 New German texts, reviewed by the owner in the diff.

## Answers after F10 was blocked (owner: all recommendations (a), F10a test list accepted)
- Q215 (a) F10 is split: F10a details editor C3, F10b add-videos dialog W3
  with W4 and queue "+", F10c "Details bearbeiten" W5 and queue "x"; each
  with "Gate: test list".
- Q216 (a) New core QueuePort.clear for "x", after "Warteschlange wirklich
  leeren?".
- Q217 (a) "+" and "x" in the "Warteschlange" group with tooltips, disabled
  without a channel.
- Q218 (a) Preparing on the core executor with "Videos werden vorbereitet
  ..."; missing files in one message.
- Q219 (a) Duplicates get "(bereits in der Warteschlange)" or "(bereits
  hochgeladen)"; nothing is blocked.
- Q220 (a) "Abbrechen" or closing W3 discards the drafts without asking.
- Q221 (a) Old C3 fields plus "Speziell für Kinder"; notify subscribers,
  auto levels and stabilize only for new uploads; privacy wording as in the
  templates window; F7 components for notifications and playlists; old C3
  length counters.
- Q222 (a) Thumbnail chooser with an image filter and "Alle Dateien".
- Q223 (a) Old texts plus the new ones, reviewed by the owner in the diff.

## Answers before F10b, F10c and F11 (owner: all proposals accepted, test lists accepted)
- W1 F10b as in docs/test-lists/F10b.md P-a to P-e: drafts kept in the
  dialog, several rows selectable, the editor shows the focused row and
  keeps its edits; old W3 buttons ("+", "↑", "↓", "-", "x", "T"); W4 with
  the channel's templates (not binned), "Einspielen" replaces the drafts'
  values; "Hinzufügen" confirms in list order, a refusal keeps the dialog
  open; queue "+" in the "Warteschlange" group.
- W2 F10c as in docs/test-lists/F10c.md P-a to P-e: core
  QueuePort.clear(ClearQueue(accountId)) removes every entry of the
  account, a running one cancelled first, no cleanup scripts, one
  QUEUE_ENTRY_REMOVED each; queue "x" with the old question; item menu
  "Details bearbeiten" in every state but SUCCESSFUL; in W5 the insert-only
  options show while the video has no video id (deliberate refinement);
  "Übernehmen" with the version read at opening, a refusal keeps the
  dialog open.
- W3 F11 as in docs/test-lists/F11.md P-a to P-h: check at every desktop
  start after the main window, silent without an offer or on failure;
  offer dialog "Update verfügbar" ("Installieren"/"Später", or "Zur
  Download-Seite" for link-only offers); the three Q62 choices while
  uploads run; indeterminate download progress, UPDATE_PENDING with
  "Installation abbrechen", UPDATE_FAILED with "Erneut versuchen";
  UPDATE_HANDED_OVER closes the app like "Beenden" without the close
  question; release notes dialog at start and from "Hilfe" > "Neue
  Funktionen"; settings group "Updates"; new texts reviewed by the owner.
- Q224 (a) (owner, changed from (b)) Release notes in a JavaFX WebView;
  new dependency javafx-web (accepted by the owner, about 70 MB more in the
  packaged builds); links open in the system browser.

## Owner request 2026-12-18
- X1 Script editor autocompletion becomes a version 1 feature (ADD section 1,
  plan step F15): basic completion is enough, no full language server. Its
  details are asked before its test list.
- X2 The app keeps running when the main window is closed; starting it
  again connects to the running app and shows its window (ADD section 11).
  Details are asked in Q229-Q232.
- X15 (owner 2026-12-29) The playlist service is a part of stfu-ok, used only
  by stfu-ok and its control program, not a general service for other apps.
  Replaces any earlier idea of a separate part for different apps. Planning
  keeps its security just as complex as working with stfu-ok needs (today one
  access key as a Bearer token, TLS); no extra token kinds, scopes or client
  registration for other apps. X9 (any machine) stays.
- X14 (owner request 2026-12-28) A migration assistant, a phase of its
  own (MG) after phase TI. On start, when the database is empty: a dialog
  asks whether to import; no closes it and shows the empty app; yes lets
  the user choose the folder of the old stfu; on confirmation the import
  runs (phase TI), on cancel the empty app is shown; after the import the
  user is asked to sign in to YouTube again, and the app is shown whether
  they do or not. The old YouTube connection cannot be taken over: stfu-ok
  has its own OAuth client, and tokens are never imported (D3). MG1 decides
  the details with the owner.
  Owner's direction for MG1 and TI1 (2026-12-28, details confirmed there):
  when the old app has several accounts, the user picks one; a flag in the
  database says whether the start dialog was already answered (existing
  databases need it set); a menu entry starts the assistant, shown only
  while the database is empty; the user picks the old stfu's root folder
  (the one with STFU.AutoUploader.exe), and the app finds `settings` (and
  `lib`) itself where it can. Confirmed by the owner the same day:
  - Another channel: on the first sign-in after the import, the imported
    data moves to the channel that signs in (nothing is lost).
  - Several old accounts: with only one, nothing is asked; the queue and
    archive entries of the accounts not picked are left out, and the result
    says so (TI1 checks it in the old files).
  - The flag is set when the start dialog is answered; databases that
    already have data get it set by their migration. "Empty", for the menu
    entry, is D3's rule: no templates, directories, queue or archive.
  - Folder: the user picks the root; when the `settings` folder itself is
    picked, the app goes one level up; when a folder above the root is
    picked, it looks one level down; otherwise it says what is missing.
  - When an imported template has C# scripts, the assistant also sets that
    folder as the Legacy C# Support folder.
- X13 (owner request 2026-12-28, withdrawn by the owner the same day)
  Several YouTube accounts at the same time: not needed, because the old
  connection cannot be taken over anyway (X14); version 1 keeps one
  connected account (SingleAccountPolicy, Q96, A1).
- X12 (owner request 2026-12-28) For later, only prepared, nothing built
  yet: a compatibility mode for templates on Windows. The user gives the
  location of the original C# stfu (the old app, installed on their own
  machine); if its requirements are met, a template's scripts run as C#
  through Roslyn, as in the old app, instead of the Kotlin scripting. A
  placeholder phase CS in docs/PLAN.md; its requirements step (CS1) decides
  the details with the owner, and its place in the order is decided when it
  is refined (decided: "Order of CS, YT and G"). It touches the fixed decision "Scripts: Kotlin scripting host
  API" in CLAUDE.md, which CS1 brings to the owner.
- X11 (owner request 2026-12-27) A light and a dark mode for both
  programs (stfu-ok and the control program), added with the high contrast
  style of AC4. A setting "Darstellung" in Einstellungen > Oberfläche (the
  control program: its settings): "Wie das System" (default), "Hell",
  "Dunkel"; "Wie das System" follows the system's light or dark choice
  live (JavaFX 27 Platform.getPreferences().colorScheme). The system's
  high contrast setting always wins. AC4 puts every colour of the app into
  a palette; step AC4b adds the dark palette and the setting. Every palette
  passes the same contrast checks (WCAG 1.4.3, 1.4.11).
  Changed (owner 2026-12-27, with the AC4 test list): "Darstellung" has a
  fourth choice "Hoher Kontrast" on every system, Windows included (black
  on white, the app's own palette); on Windows the system's high contrast
  is also followed by itself.
- X10 (owner request 2026-12-26) New phase AC (accessibility), a
  placeholder: it is refined once the other work on version 1 is done and
  before G, so that version 1 is accessible when it is released. Order now:
  F, PS, KB, YT, AC, G, LR, H.
  Changed (owner 2026-12-26): AC comes after KB and before YT. Order now:
  F, PS, KB, AC, YT, G, LR, H.
- X9 (owner 2026-12-21) The playlist service must run on ANY machine that
  is suitable to run a service: Windows, macOS, Linux (with or without
  systemd), a home server, a vServer on the internet, a Raspberry Pi. The
  Pi was only one example; no design may assume one platform, one
  architecture or a local network.
- X8 (owner 2026-12-19) Q263: the "taskbar entry" is a tray icon while the
  app runs in the background. Where no tray icon can be shown (desktop or
  its settings), closing the window in any way other than "Datei >
  Beenden" asks whether the app goes on in the background or quits. If
  Google wants money for gmail.send, mail notifications get another way:
  step YT5, decided later.
- X7 (owner request 2026-12-19) New phases and steps: PS (playlist service,
  placeholder, right after F), KB (keyboard control and UI overhaul, after
  PS), YT (official YouTube client, after KB and before G), G6 (two JARs),
  LR (Linux package repositories, after G), H2 (documentation comments).
  Order: F, PS, KB, YT, G, LR, H. Details: Q260-Q270.
- X6 (owner review 2026-12-19) Two new steps: F17 fixes uploads and the
  queue (progress, versions, kept entries, categories at start), F18 revamps
  the UI (distances, run controls, templates window, settings dialog).
  Details: Q251-Q259 (F17: Q251-Q255, F18: Q256-Q259).
- X5 (owner request 2026-12-18) New step F16: the language changes live,
  without a restart (replaces "after a restart" of Q137 and Q242 once F16
  is done). Details: Q246-Q250.
- X4 (owner request 2026-12-18) The documentation step H1 also writes an
  AI/LLM-friendly user guide: one linkable, self-contained file with every
  setting and feature and goal-oriented recipes, so an AI given the link
  and the user's goal can tell them exactly how to set up the app.
- X3 English is the second language (replaces "not planned yet" of Q153);
  F13a translates, F13 lets the user choose. Details: Q239-Q245.

## Answers before F12-F15 (owner 2026-12-18: no split for F12 and F13, everything else accepted)
- Q225 F12 is not split: one step does the close question, "Logverzeichnis
  öffnen", the single instance and running in the background.
- Q226-Q232 (a) as asked; Q237, Q238 (a); Q233-Q236 (a).
- Q239 F13 is not split: one step translates and adds the selection.
- Q240-Q245 (a) "for now"; the owner asked whether a live change of the
  language would be possible (answered in the report).
- Y1 The owner is away and delegated open details of F12-F15 to Opus
  ("make a decision to your best judgement"); such decisions are listed as
  Z-items below with "(Opus)".

## Answers before F17 and F18 (owner 2026-12-19)
- Q251-Q259 (a) everywhere. Q253 replaces SC7 and Q22h "archived on
  completion ... removed": a successful entry stays in the queue and is
  archived as well. Q257: start and stop are exclusive for the queue and
  the AutoUploader. F17 and F18 run one after another without a stop.

## Answers before F16 (owner 2026-12-18)
- Q246-Q250 (a): everything with texts switches live at "Speichern", any
  time, without a question; the main view is built again in place; the
  restart hint is dropped; YouTube names per language as today.

## Answers in PS1 (owner 2026-12-21: (a) for every question not named below)
- Q272, Q274, Q276-Q281, Q283-Q292, Q294-Q296, Q300, Q301 (a). Read every
  answer with X9 (any machine): Q279 works for every machine without a
  browser, not only a Pi; Q291 the credential store where the machine has
  one (Windows and macOS have one also without a desktop session), else the
  owner-readable file; Q293 below.
- Q273 open: the owner proposes the service always as an OS service
  (systemd and its alternatives), the window in stfu-ok, and a separate
  small program that only controls the desktop use. Asked again in
  Q302-Q309. Until then the parts of Q278 (listening in desktop mode),
  Q287 (service settings in desktop mode) and Q297 (b) that depend on the
  desktop mode wait for Q302.
- Q275 open: the owner asked what gRPC is and whether it is safer or better
  (explained in the session: not safer, security comes from TLS in both
  cases; see Q275).
- Q282 (a), but a private or unlisted video without a schedule is checked
  every hour, not every 30 minutes.
- Q293 (a), for every OS (X9): the JAR runs wherever Java 25 runs; the
  service setup per OS is asked in Q304. On start the service asks whether
  it shall set itself up as a user service: "Ja", "Nein", "Nicht mehr
  fragen" (details Q306).
- Q297 (a) and (b): the window shows failed tasks, and a desktop
  notification is shown (who shows it: Q303).
- Q298 Names: "STFU-OK Playlistservice" in texts, stfu-ok-playlistservice
  for the JAR and the instance folder.
- Q299 (a): CLAUDE.md now covers legacy-playlistservice/ (done in PS1).
- Second round (owner 2026-12-21): Q275 (a), no gRPC. Q302 (a) replaces
  Q273: three parts (headless service, window in stfu-ok, small control
  program "STFU-OK Playlistservice"); the desktop-mode parts of Q278, Q287
  and Q297 (b) follow Q303, Q308 and Q309. Q303, Q305-Q309 (a).
- Q304 (a), changed: the user chooses between a user service and a system
  service; for a system service an admin prompt comes up. The service-setup
  question (Q293, Q306) therefore offers "Benutzerdienst", "Systemdienst",
  "Nein", "Nicht mehr fragen". How the prompt and the system service work
  per OS: Q310, Q311.
- Q310 (a): pkexec/sudo and /etc/systemd/system on Linux, the password
  dialog and a LaunchDaemon on macOS, UAC and a Task Scheduler task "at
  system start" on Windows (no WinSW). Q311 (a): the system service runs as
  the user who set it up; the server guide also describes a dedicated
  account "stfu-ok-playlistservice" (owner: "good idea").

## Answers ahead of KB, YT and LR (owner 2026-12-25)
- Q271 (a): trust SystemTray.isSupported, plus a setting "Kein Tray-Symbol
  sichtbar" that makes closing the window ask; KB4 still checks whether a
  better test exists on Linux.
- Q265 (a): the domain is <user>.github.io, verified through Search Console.
- Q266 (a): the client secret goes into the release build from a CI secret,
  never into the repository; self-built copies use their own client.
- Q267 (a): GitHub Pages hosts the apt and rpm repositories; (b) the
  owner's server only if the files outgrow Pages.
- Q268 (a): .deb and .rpm only.
- Q269 (a): the package build writes a marker into the installed files.
- Q270 (a): detekt with its rules for undocumented public classes,
  functions and properties checks the KDoc in the build (a new dependency);
  Dokka can make HTML from the same comments. The owner accepted that the
  community Maven plugin may lag behind a new Kotlin release.
- Still open: Q260-Q262, Q264.

## Answers before PS7c (owner 2026-12-25)
- Q312 (b): PS7c is one step, not split.
- Q314 (c): the control program shows the service on this computer (read from its instance folder) by default,
  plus "anderer Dienst" with address, access key and remembered certificate entered like in stfu-ok.
- Q313, Q315-Q320 (a) as recommended: shared desktop modules; start through a separate process and stop through
  POST /api/v1/stop; the service JAR next to the program's JAR or from a setting; the program's own folder
  "stfu-ok-playlistservice-control"; failed-task notices every 60 s; start with the login now, per OS; language
  like stfu-ok. The setup question (Q306) in the control program moves to PS9 like stfu-ok's (PS7b P10).
- The PS7c test list is accepted (docs/test-lists/PS7c.md).

## Answers before PS8-PS10 (owner 2026-12-25)
- Q321-Q332 (a) as recommended; the test lists of PS8, PS9 and PS10 are accepted. PS9 is split into PS9a (user
  service, the question, start/stop through the manager) and PS9b (system service, switching, removing); the owner
  asked for PS8, PS9a, PS9b and PS10 in a row.

## Answers before KB1 (owner 2026-12-26)
- Q261 (a): single-letter keys act only when no text field has the focus;
  Esc leaves a text field.
- Q260 (c): one list of commands, each with a Ctrl+letter shortcut that is
  the same in the JavaFX windows and in the later console view. Not used:
  Ctrl+I/M/H/[ (Tab, Enter, Backspace, Esc in a terminal), Ctrl+Shift+letter,
  Ctrl+digit, Ctrl+Shift+C/V and the editing keys Ctrl+A/C/V/X/Z/Y. Moving
  around by arrow keys, Tab, Enter, Esc and the mouse; a shortcut bar like
  nano's where a window has room. KB1 writes only the table; the console view
  (cursor, mouse, layout, library) is designed in the CLI phase as a UI
  adapter of its own that looks as close to the JavaFX windows as a character
  grid allows (no thumbnails). With (c) there are no single-letter commands,
  so of Q261 the Esc rule applies.
- Q262 (a): every menu entry shows its shortcut, F10 opens the menu bar, and
  the menu is regrouped by task (for example Uploads, Templates, Kanal,
  Einstellungen, Hilfe); commands that are only buttons today get a menu
  entry too. The exact grouping is part of the KB1 table the owner accepts.
- Still open: Q264.

## Answers before KB1, second round (owner 2026-12-26)
- Q333-Q337 (a) as recommended: Cmd on macOS desktop where the table says
  Ctrl (Einstellungen on Cmd+,), the console always Ctrl; Enter, Esc, Del,
  F2, F5, F10, arrows, Tab and Space as usual; a letter keeps one meaning for
  the same kind of command; list items have a focused item with its keys,
  Enter opens a queue entry's "Aktionen"; Ctrl+PageUp/PageDown switch tabs,
  the main window's tabs also in the menu.
- Q338 (a) with the owner's order: Datei, Kanal, Templates, Uploads, Hilfe.
- The KB1 test list is accepted (docs/test-lists/KB1.md).
- The KB1 shortcut table (docs/analysis/12-shortcuts.md) is accepted as
  written (owner 2026-12-26), including that rarely used and destructive
  commands have no shortcut and their menu entries show none, and that
  Ctrl+J, Ctrl+B and Ctrl+W are left out.

## Answers before KB2 (owner 2026-12-26)
- Q339 (a): the menu writes shortcuts with the key names of the ResourceBundle on
  Windows and Linux ("Strg+E", "Entf", "Bild ab" in German), the symbols on
  macOS as JavaFX shows them.
- The KB2 test list is accepted (docs/test-lists/KB2.md), with one change: the
  menu "Hilfe / Support" keeps its name.

## Answers after KB2 (owner 2026-12-26)
- Q340 (a) and (b): in KB3 every button with a shortcut shows it in its
  tooltip, "Hilfe / Support > Tastenkürzel" opens an overview of the shortcut
  table grouped by window, and the templates window and the playlist service
  window get a small menu bar of their own; other windows get no menu bar.

## Answers before KB3 (owner 2026-12-26)
- KB3 stays one step (the proposed split into KB3a-KB3e is not taken).
- Q341 (a): "Nein" is the default (Enter) and the Esc answer of the yes/no
  questions that are hard to undo: Warteschlange leeren, Template endgültig
  löschen, Papierkorb leeren, the playlist service window's questions,
  Beenden while uploads run, and trusting a new certificate. The update
  question keeps its default.
- Part A of the KB3 test list is accepted as recommended.
- Q342 (b): the templates window's menu bar has "Template" (Neues Template,
  Duplizieren, Nach oben, Nach unten, Löschen, Alle löschen, Speichern,
  Verwerfen, Schließen), "Bearbeiten" (the commands of the slot, planned-videos
  and JAR lists) and "Ansicht" (the seven tabs); list entries show no key, their
  keys act on the focused list.
- Q343 (a): the playlist service window's menu bar has "Verbindung", "Kanäle"
  and "Aufgaben"; an entry opens its tab first.
- Q344 (a): the overview "Tastenkürzel" reads a list in the resources that a
  test compares with the views; it opens with "Hilfe / Support > Tastenkürzel"
  and F1.
- Parts B-E of the KB3 test list are accepted as recommended.

## Answers before KB4 (owner 2026-12-26)
- Q345 (a): the tray menu has "Fenster anzeigen", "Alles starten / Alles
  stoppen", "Warteschlange starten / stoppen", "AutoUploader starten /
  stoppen" and "Beenden".
- Q346 (a): the queue entry's "Aktionen" button is centered vertically.
- The KB4 test list is accepted as recommended (docs/test-lists/KB4.md),
  including the shared module stfu-desktop-tray and the setting "Kein
  Tray-Symbol sichtbar".
- KB4 is merged although its macOS CI job got no runner twice (owner
  2026-12-26); the other three jobs were green.

## Answers in AC1 (owner 2026-12-26)
- Q347 (a): WCAG 2.2 level AA as it applies to desktop software (as EN 301 549
  chapter 11 does) is the checklist; no formal conformance report.
- Q348 (a): no screen reader bridge on Linux; a known limit, and the later
  console view serves screen reader users there.
- Q349 (a): if the main window's JFXPanel hides its content from screen
  readers, the owner is asked again with the facts.
- Q350 (a): Opus writes a screen reader checklist per window (NVDA or Narrator
  on Windows, VoiceOver on macOS); the owner runs it; Opus fixes with tests.
- Q351 (a): the app follows the system scaling and works at 200 %.
- Q352 (a): a high contrast style that follows the system's high contrast
  setting where JavaFX reports it.

## Answers after AC2 (owner 2026-12-27)
- Q353 (a), then (b): the owner's Narrator check (Windows 11, 2026-12-27):
  the settings window (a JavaFX Stage) is read as expected; in the main
  window (JFXPanel in a Swing JFrame) moving the focus with Tab is not
  announced, only clicked buttons are read. So the main window and the
  control program become JavaFX Stages like every other window. The Windows
  taskbar progress (DEC G2) is kept: it moves to the Stage's taskbar button
  (steps AC2b, AC2c). This replaces the fixed decision "Swing host window
  with JavaFX content (JFXPanel)" in CLAUDE.md.
- AC2b test list accepted as proposed (docs/test-lists/AC2b.md): the
  Windows taskbar interface through the FFM API, the window found by its
  title, the calls on the taskbar-progress thread (replaces "AWT event
  thread" in G2), the Swing host already on the new path, Windows-only
  integration tests in the Windows CI job. AC2b is merged although its macOS
  job got no runner twice (owner 2026-12-27).
- AC2c test list accepted as proposed (docs/test-lists/AC2c.md): both
  windows are JavaFX Stages (StageHostFrame, StageWindowHost), JavaFX
  started by the programs (FxStart) with implicit exit off, the shells on
  the JavaFX thread, the close hint and question as JavaFX dialogs, no Swing
  in production code (architecture rule noSwing).

## Answers before AC4b and AC6 (owner 2026-12-28)
- The AC4b test list and the AC6 outline are accepted as proposed
  (docs/test-lists/AC4b.md, AC6.md).

## Order of AC5 and AC6 (owner 2026-12-28)
- AC6 (the accessibility documents) comes before AC5 (the owner's check by
  hand) and depends on AC4b only, assuming the check finds no issues; what
  it finds is added to AC6's texts in AC5. Both AC4b and AC6 are prepared
  together for review (test lists docs/test-lists/AC4b.md and AC6.md).

## Answer during BUG1 (owner 2026-12-28)
- Q371 (a): on Linux the tray is an own StatusNotifierItem with its menu
  (com.canonical.dbusmenu) on the session bus, through the app's dbus-java
  5.2.2, in stfu-desktop-tray for both programs; used where a
  StatusNotifierWatcher has a registered host, which is then the check for
  a visible tray (Q271) on Linux; AWT stays on Windows and macOS and on
  Linux without a host. Split into BUG1a (icon and click) and BUG1b (menu).

## Answer during AC5 (owner 2026-12-28)
- Q370 (a): AC5 is done with the owner's first run (K2 fixed) and tagged
  step-AC5. A new step AC5b at the end of phase YT (before phase G) runs
  the same list (docs/test-lists/AC5.md) with a signed-in channel, fixes
  its findings with tests and updates the AC6 texts. BUG1 comes next.

## Answers before PS11 (owner 2026-12-29)
- Owner request: no automatic start by default; the control program keeps "Starten" and gets a checkbox that starts
  the service when the window opens. It never stops the service when the window closes.
- Q373 (a): with the box ticked, once per program start, the first time the window is shown; only the service on
  this computer, only while "läuft nicht"; opening the window again from the tray starts nothing.
- Q374 (proposal): the checkbox is in the settings dialog, group "Playlistservice", under folder and JAR, off by
  default, stored in control.properties, disabled for "Ein anderer Playlistservice".
- Q375 (b): the control program hands its start argument `--stfu.playlistservice.google.client-file=<file>` on to a
  service it starts with `java -jar` (never to a service manager).
- The PS11 test list is accepted (docs/test-lists/PS11.md).

## Answers after CS7 (owner 2026-12-29)
- Q376 (c), in the owner's words: the checks by hand that need a channel (the rest of CS7, C# and accessibility)
  need a Windows test JAR with a mocked YouTube account. New step CS7a builds it; it is test tooling, never part of
  a release. The owner does not run it on 2026-12-29. Whether AC5b moves to it: Q378.
- BUG5 is not a 200 % problem: windows can grow taller than the screen at any scaling (the settings window at
  100 % too, now that it holds so many settings). It is fixed for every window.
- Owner request (widens Q376): for now, the build offers a mock JAR besides the regular snapshot JAR, in general and
  not only for Windows, so that the owner can test the whole app at any time. The regular JAR stays as it is (with
  the real YouTube adapter) and is never replaced by the mock JAR. Step CS7a builds it.
- Q264 (b): mail notifications go over SMTP with the user's own mail server; the gmail.send scope is dropped.
  YT5 is no longer a placeholder and no longer waits for YT1's cost; its details are questions to the owner first.
- Q377: both programs (stfu-ok and the control program) get the new settings layout, the group headings as a list on
  the left and the chosen group on the right, as part of BUG5.
- Q378: the owner does not mind where AC5b goes, but wants ONE big Windows check (the rest of CS7, the AC5.md list
  and every other open check by hand) with the mock JAR, and only after it is ensured to work from start to finish.
  So AC5b leaves phase YT (replaces where Q370 put it) and joins CS7; new step CS7b makes sure the list works before
  the owner gets it.
- Order (owner 2026-12-29): bug fixes first. BUG3, BUG4 and BUG5 come before CS7a.

## Answers to the BUG6 questions (owner 2027-01-01, docs/test-lists/BUG6.md)
- Q404 (neither a nor b): while a sub window is open, the main window cannot be used, as in the old app (its sub
  windows open with ShowDialog). So every window opened from the main window is modal over it; the Help menu cannot
  open a second "Neue Funktionen". The one exception is "Playlistservice": it is the playlist service program's own
  window (Q272 a), so it stays a window of its own, not modal and without an owner (owner 2027-01-01).
- Q405 (a): the check box of a row in "Prozesse wählen" takes its row's name, as the cell has it.
- Q406 (a), else (b): the notes area answers UI Automation as a read-only text area (JavaFX role TEXT_AREA, its
  text, selection and caret; named by the heading tied to it), checked on the Windows runner. If UI Automation still
  gets no name there, the smoke test's Tab check leaves the notes area out (Q397).

## Answer to Q403 (owner 2027-01-01)
- Q403 (a): RN2 is merged although AC7 test 27 (`MockWindowsSmokeIT`) is red on the Windows runner; a bug step BUG6
  looks into it (before RN3): whether a focus change reaches UI Automation on Windows.

## Answers to the RN1 questions (owner 2026-12-31, docs/analysis/19-naming.md)
- Q398 (b): the config keys become `stfuok.*` (`stfuok.database.file`, `stfuok.playlistservice.folder`,
  `stfuok.control.hidden`, ...) and the environment variables `STFUOK_*` (`STFUOK_DATABASE_PASSWORD`,
  `STFUOK_GOOGLE_CLIENT_ID`, ...); the JavaFX node keys `stfuok.a11y.*` and `stfuok.reflow`. Overrides the key and
  variable names of earlier decisions (Q72, Q75 and others).
- Q399 (b): `stfu.db` becomes `stfu-ok.db`, the backups `stfu-ok-<UTC time>-v<schema version>.db`, the mock's
  `stfu-mock.db` `stfu-ok-mock.db`, the style sheet `ui/stfu-ok.css`, and `credentials.enc` gets a new mark instead
  of `STFUCRD1` (an old file can no longer be read: sign in again). Overrides DEC Q72 (file name) and Q90 (mark).
- Q400 (a), with a rule (owner): where the user sees the app's name, it is written in capital letters, "STFU-OK".
  "Neue Funktionen von STFU-OK" / "New features of STFU-OK", "STFU-OK – Google-Anmeldung" / "STFU-OK – Google
  sign-in", "... zu STFU-OK zurückkehren" / "... return to STFU-OK", and every other text that says "stfu-ok"
  (`templates.header.jars`, `database.startFailed.action`, `jobError.PLAYLIST_SERVICE_NOT_SET_UP`, the tray tooltip,
  the notifications' app name). File, folder, JAR and program names stay lowercase (`stfu-ok.jar`,
  `stfu-ok-playlistservice.jar`).
- Q401 (owner): the app is not public yet, so nothing is done for old names: no code, no script, no README note.
  After RN3, Claude may rename the owner's own files on this computer by hand (shell commands, asked first, never
  committed): the database and backups in the app data folder, the mock's database, the keys of a
  `database.properties`. `credentials.enc` cannot be converted (Q399 b): it is moved aside and the owner signs in
  again.
- Q402 (a): MG1's file becomes `docs/analysis/20-migration-assistant.md`.

## Answer to Q397 (owner 2026-12-31)
- Q397 (new choice, owner): the release notes become Markdown files, one per language, kept in the repository and
  part of the build. "Neue Funktionen" and the update window show them in a read-only RichTextFX text area (headings,
  paragraphs, lists, bold, italic, code, links); commonmark-java reads the Markdown (new dependency, accepted by the
  owner, only inside the UI adapter). A link is a styled range of the text: a click or Enter with the caret inside it
  opens it in the system browser (no segment type of its own). A button opens the same file on GitHub in the system
  browser, for screen readers, which cannot read the RichTextFX area on Windows. The WebView and javafx-web go away
  (overrides Q224). Where the files lie, their names, the button's text and the release assets: the step's test list
  (AC7).

## Answer during CS7b (owner 2026-12-30)
- Q396 (a): the unnamed lists, tables, table rows and the "Neue Funktionen" pane are fixed inside CS7b: the audit
  asks a name of every list and table; each gets the text of its visible label, or a new a11y text where it has
  none; table rows are named by their cells' texts; "Neue Funktionen" starts on a named control.

## Answers before the CS7b test list (owner 2026-12-30)
- Q393 (c): every window of the big check gets one smoke pass on the Windows CI runner (it opens from its menu or
  key, its title and first focused control reach UI Automation); the details are JavaFX tests on every system.
- Q394 (a): what no machine can check (what a screen reader speaks, how high contrast and 200 % look, the taskbar's
  bar, the C# template with the owner's old installation) stays in the list, marked "by hand", each with what CI
  checked for it.
- Q395 (a): the check uses `stfu-ok-mock-windows-test.jar`, `stfu-ok-playlistservice-control-windows-test.jar` and
  `stfu-ok-playlistservice-mock.jar` from one commit.

## Answers during CS7a (owner 2026-12-30)
- Q389 (a): the mock is a module of its own, `stfu-ok-mock` (depends on stfu-app and stfu-testkit); its Spring
  configuration replaces the Google adapter's beans with fakes; `mvn package` builds `stfu-ok-mock.jar` next to
  stfu-app's JAR; the release packages only stfu-app, and an architecture test keeps stfu-app free of the mock.
- Q390 (a): `mvn package -Pwindows-test` builds the Windows variants (JavaFX for Windows by its classifier) on Linux:
  `stfu-ok-windows-test.jar`, `stfu-ok-mock-windows-test.jar` and the control program's.
- Q391 (the proposal): signed in from the start to the test channel "stfu-ok Testkanal (Mock)"; "Verbindung lösen"
  and "Anmelden" work without a browser, the mail sign-in likewise ("test@example.invalid"); an upload runs about
  10 s per video with its progress and then succeeds with a made-up id, nothing leaves the computer; three playlists
  "Testplaylist 1" to "3"; categories and languages the fixed list of the fake; a mail notification only goes to the
  log; its own database and log by default (`stfu-mock.db` in the app data folder); the window titles say "(Mock)".
- Q392 (a): the playlist service gets a mock JAR too (`stfu-ok-playlistservice-mock.jar`): a test channel, its
  playlists, a task runs at once; the control program needs no mock of its own.
- CS7a is split (as the plan allows): CS7a1 the stfu-ok mock (Q389, Q391), CS7a2 the Windows test JARs (Q390), CS7a3
  the playlist service mock (Q392).

## Answer during BUG5a (owner 2026-12-30)
- Q386 (a): the main window's queue keeps room for 3 entries, the watched paths and the videos not to upload for 5
  rows; they shrink to that before the window scrolls, so at 640 x 512 (a 1280 x 1024 screen at 200 %) it does not.
- Q387 (a): the watched paths keep room for 3 entries like the queue (an entry is about 90 px in both); the videos not
  to upload 5 rows.
- Q388 (a) (replaces the numbers of Q386 a and Q387 a, which were answered on a wrong measurement): the queue and the
  watched paths keep room for 2 entries, the videos not to upload 5 rows; at 200 % on a 1920 x 1080 screen (a
  maximized window of about 960 x 485) nothing scrolls vertically.

## Answer during BUG4 (owner 2026-12-30)
- Q385 (a): Enter in the Legacy C# folder field saves the dialog, as Enter does in every dialog; the folder is checked
  when it is chosen with "Durchsuchen..." or when the field is left. The Enter part of BUG4 test 9 is dropped.

## Answer during BUG3 (owner 2026-12-29)
- Q380 (a): the BUG3 fix is shown to work on the Windows CI runner before the owner checks it: a test opens a
  window with a menu bar, presses F10 and reads the name of the focused element over Windows' UI Automation
  (PowerShell), without a sign-in. The owner's check stays part of the big Windows check (CS7).
- Q379 (a): when a menu of a menu bar opens (F10, a click or the arrow keys), its popup's item list (the node with
  the role CONTEXT_MENU) gets the menu's text as its accessible text. F10 stays as DEC Q262 a says. Only public
  JavaFX API; that the popup has one such node is JavaFX's internal layout, so a JavaFX test and the Windows CI test
  (Q380) fail if an update changes it. The fix is step BUG3a.
- Q381 (a) (after BUG3a's Windows test showed the focused element already named, in German and English): a Windows
  CI test records what Narrator reacts to (UI Automation's focus-changed and menu-opened events, with each element's
  name and type) while F10 opens the first menu; the unnamed element it finds is fixed with that test as RED. Until
  then the Q379 a fix is not made.
- Q382 (b) (the event recording found the popup's Menu element unnamed and no focus event after our F10): BUG3a does
  Q379 a, and our F10 also puts the focus on the first entry of the opened menu (the one Down reaches), so Windows
  gets a focus event. F10 still opens the first menu (DEC Q262 a). The RED tests are the event recorder on the
  Windows CI runner.
- Q383 (a): every popup of a menu bar that opens with the keyboard gets the focus on its entry one pulse later (the
  next menu with right or left on the entry Down reaches, a sub menu on its first entry as JavaFX chooses), so Windows
  is told; a menu opened with the mouse is not changed.
- Q384 (a): our F10 focuses the entry JavaFX's Down reaches: separators and hidden entries are skipped, a disabled
  entry is not; test 7 says so.

## Answer during CS5 (owner 2026-12-28)
- Q372 (a): stfu-ok carries the host's C# source in `stfu-adapter-legacy-csharp` and compiles it on the user's
  machine the first time it is needed, with the csc.exe of .NET Framework, into the app data folder
  (`legacy-csharp/stfu-ok-legacy-csharp-host.exe`), again when the source's SHA-256 changes. A missing csc.exe or a
  failed compile counts as requirement 6 (DOTNET). No Windows build step and no exe in the package; the CS5 test list
  is accepted as written.

## Answer during CS2 (owner 2026-12-28)
- Q368 (a): the spike runs on a branch spike/CS2-roslyn with one commit
  holding only the spike and its own Windows workflow; pushed, its run
  read, never merged into main, deleted on GitHub afterwards only with the
  owner's OK. "Never committed" means "never in main"; only the findings
  go to analysis/17.
- Q369 (a): the host is built with the C# compiler that comes with .NET
  Framework (csc.exe), with no .NET SDK, and calls Roslyn by reflection;
  its tests are the ScriptPort contract tests run from Maven on the Windows
  CI job (the Roslyn 1.3.2 NuGet packages downloaded for them only). This
  replaces the .NET SDK that Q358 assumed.

## Answers to the CS1 questions (owner 2026-12-28)
- Name: the feature is called "Legacy C# Support" in every text (German
  and English); "veraltet" is not used.
- Q358 (a): the host is a .NET Framework 4.8 console program in this
  repository, built and tested in the Windows CI job; with as few
  connections to the rest of the app as possible, so that Legacy C#
  Support can easily be removed in a later build.
- Q360 (c): CS builds no import; the import of the old templates gets a
  phase of its own (phase TI, after CS and before YT).
- Q361 (b): one host process per video; a timeout only hits that video.
- Q363 (a): Opus adds the line to CLAUDE.md.
- Q364 (a): problems are reported as for Kotlin (DEC QL14), a deliberate
  difference to the old app.
- Q365 (a), changed: the checkbox is always shown in the template's expert
  mode (as the last item of the scripts part), whether a folder is set or
  not, with the red message when a requirement is missing; the folder
  setting is the last item of the settings, in its own group "Legacy C#
  Support".
- Q366 (a), changed: "Legacy C# Support" in place of "veralteter
  C#-Modus"; the other texts as proposed.
- Q367 (b): the three C# standard functions are listed too, for example on
  a tab of their own in the expert mode (placed in the CS6 test list).
- Q356 (a): only the Roslyn DLLs of the user's `lib` folder, run by
  stfu-ok's own host; the core fills `<field>` and `<<< >>>`.
- Q357 (a): the host reads the three standard functions at run time from
  the user's STFU.Lib.Youtube.Automation.dll
  (StandardFunctions.GlobalFunctions); that DLL is one more requirement.
- Q362 (a): Windows only; on macOS and Linux neither the folder setting
  nor the checkbox is shown, a template with the box ticked shows the red
  message there.

## The legacy C# mode (owner 2026-12-28, before the answers to Q356-Q367)
- Purpose: a courtesy for power users who cannot rewrite their old C#
  scripts in Kotlin yet. stfu-ok does nothing to push users towards it;
  every text calls it outdated (legacy) and says that Kotlin is the way to
  use the new app.
- stfu-ok ships no Roslyn and no .NET; the user makes their own old
  installation work.
- The settings take the folder of the user's old stfu installation.
- Each template has a checkbox, as hidden as possible, that sets it to the
  legacy mode (so the language is chosen per template; Q359 is answered).
- When the box is ticked and a requirement is not met (for example no
  .NET), a red, clearly visible message right at the checkbox says what to
  do.
- Such a template can still be used: every `<<< >>>` block gives "".

## Order of CS, YT and G (owner 2026-12-28)
- After phase AC (AC5 stays where it is) comes phase CS (DEC X12); CS1
  depends on AC5, and this order is the owner's go for it.
- BUG1 (the tray icon does nothing on KDE Plasma) is fixed right after
  AC5 (owner 2026-12-28).
- Then phase TI, the import of the old templates (owner 2026-12-28,
  Q360), then phase MG, the migration assistant (X14), then phase YT
  without YT4: YT1 (after phase MG), YT2, YT3, YT5.
- Then phase G (G1-G6, E13b). YT4 (client and submission) comes after G6,
  so that Google's demo video and the YouTube audit show the released
  build with the real client id from CI; then LR and H as before.

## Answers before AC4 (owner 2026-12-27)
- The AC4 test list is accepted as recommended (docs/test-lists/AC4.md),
  with P3 changed: high contrast can always be chosen (X11).

## Answers before AC3 (owner 2026-12-27)
- Q354 (a): a JavaFX window cannot tell a screen reader its language
  (JavaFX 27 answers no UI Automation culture, macOS has no attribute): a
  known limit; the app follows the system language by default.
- Q355 (a): JavaFX cannot announce a status (no live region or
  notification event on Windows, no announcement on macOS): a known limit;
  the status texts are named and can be read where they are, the upload
  events come as desktop notifications where the template turns them on.
- The AC3 test list is accepted as proposed (docs/test-lists/AC3.md).

## Decisions by Opus during F12-F15 (owner delegated, Y1)
- Z1 (F12) The one-time hint after closing the window is an information
  dialog, not a desktop notification: the notification port only knows
  video events, and a plain-text kind would need new per-OS adapters. A
  marker file "background-hint-shown" beside the database remembers it.
- Z2 (F12) Only the desktop run mode exists, so "headless modes refuse next
  to a running app" (Q229) applies once a headless mode is added; until
  then every start is a desktop start. The instance folder is the folder of
  the database file (--stfu.database.file, the system property,
  STFU_DATABASE_FILE, else the default), found before Spring starts.
- Z3 (F14) The bin is a port of its own (TemplateBinPort, TemplateBinService)
  because final deletion touches paths, queue and archive. A restored
  template announces TEMPLATE_ADDED, a deleted one the new TEMPLATE_DELETED;
  changed paths and queue entries announce their usual change events.
- Z4 (F14) The bin dialog handles one selected template at a time; "Papierkorb
  leeren" covers the rest.
- Z5 (F13) Messages written before the settings can be read (database start
  errors) follow the system language, as the stored setting is not
  available yet.
- Z6 (F13) The settings dialog shows the stored language, else the running
  one; saving without touching it keeps "nothing stored", so the app keeps
  following the system language until the user chooses.
- Z10 (F18) Beyond Q258 the paths dialog's list buttons got one width too,
  and the checkbox "Video geplant veröffentlichen" and the run buttons keep
  their full text (they were cut at 1000 px). Existing FXML paddings and
  gaps (8, 12 px) are replaced by the stylesheet's 10 px.
- Z9 (F17) Q252 needed no new table: upload_resume already held the resume
  data; the version rose because it was saved through the versioned update.
  QueueRepository.saveResumeData now writes only that table. The progress
  within a chunk comes from streaming the chunk while it is sent (pieces of
  64 KiB), so it also holds with a bandwidth limit.
- Z8 (F16) There is no "Hilfe" entry for the update offer, so a language
  switch does not just close it (Q247 would lose the offer until the next
  start): it closes and opens again with its texts in the new language.
- Z7 (F13, replaced by F16, Q249: no hint any more) The restart hint is an information dialog titled with the app's
  name (the same in both languages). DesktopUiIT now checks the start rule
  (Q241) instead of "German only" (Q3), as the test machine's locale decides.

## Overrides to docs/spec
- spec/07 "Template selection": the rule is now fixed (QL13). The questions
  about candidate templates and "no template fits" are answered: one template
  per directory configuration, closest matching directory wins, empty default
  template when none matches. A directory has exactly one template.
- spec/07 "Duplicate protection": path plus archive (QL12). Size and
  modification time are not part of the definition for now. The resume
  fingerprint check in spec/05 stays.
- spec/07 "Metadata via scripts": a failing script or a timeout gives an empty
  result for that field and a log entry that explains the problem (QL14). It
  must still never crash or stop the watcher. The queue entry is not marked as
  needing attention for this.
- spec/04 "Scripting": the scripting scope is larger, see docs/V1-ADDENDUM.md
  (placeholders, preparation and cleanup scripts, extra JARs, built-in
  functions, planned videos, editor).
- docs/V1-ADDENDUM.md section 9 "Manual upload mode": replaced by Q1. Manual
  upload is the add-videos dialog and queue of the main app; A9 does not
  need to propose a separate mode or launcher.
- Features that the spec does not mention are described in docs/V1-ADDENDUM.md.
