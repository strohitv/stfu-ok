# Plan
Legend: [ ] open, [x] done, [!] blocked (see docs/QUESTIONS.md).
A step needs all its "Depends" steps done. "Read" lists the only files to read.
Paths: spec/ = docs/spec/, analysis/ = docs/analysis/. LF = docs/analysis/00-legacy-findings.md.
ADD = docs/V1-ADDENDUM.md (read only the section named in the step). DEC = docs/DECISIONS.md.
Analysis steps verify and extend LF, they do not start from zero.

## Phase A: Analysis (no application code; output goes to docs/analysis/)

- [x] **A1 Features, classes, dependencies, design PDF**
  Depends: none | Read: LF, spec/02-context.md, spec/03-goal.md
  - [x] analysis/01-features.md: verify LF section 1, inventory of features, classes, external dependencies
  - [x] read legacy-csharp/STFU-Design.pdf and note what it adds
  - [x] command line arguments, startup parameters, unattended modes (verify the single argument found)
  - [x] TODO/FIXME comments and known problems in the code

- [x] **A2 UI inventory, StandardUploader, function-to-port table**
  Depends: A1 | Read: LF, spec/04-technical-requirements.md, ADD section 9
  - [x] analysis/02-ui.md: every window, dialog and reusable UI part of the AutoUploader, each with a proposed FXML view or custom component
  - [x] the StandardUploader windows and features in detail (what it does, how it differs from the AutoUploader)
  - [x] table of every function the UI triggers and the inbound port that should serve it

- [x] **A3 YouTube operations, accounts, playlists, Gmail**
  Depends: A1 | Read: LF, spec/05-youtube-api.md, spec/06-accounts.md, ADD sections 6, 7
  - [x] analysis/03-youtube-old.md: every API operation (endpoint, method, fields, scopes, errors, quota tricks, workarounds) with the matching Google client library call and what the library does not cover
  - [x] authorization flow, local HTTP receiver, token storage, expiry handling, scopes used (YouTube and Gmail)
  - [x] playlists (list, add), categories and languages loading, thumbnail upload, video detail changes

- [x] **A4 Upload pipeline, retry, quota, throttling, resume**
  Depends: A1 | Read: LF, spec/05-youtube-api.md (Resuming), ADD section 5
  - [x] analysis/04-upload-pipeline-old.md: steps, job states, per-step retry, wait and quota logic, throttling (global or per job, parallel jobs?), editing after upload
  - [x] resume: what is stored and where (does the session address survive a restart?), restart rules, known problems
  - [x] exact rules for the quota wait and the retry constants

- [x] **A5 AutoUploader, template selection, archive, run control, taskbar**
  Depends: A1 | Read: LF, spec/07-autouploader.md, spec/08-taskbar.md, ADD sections 3, 4, 8
  - [x] analysis/05-autouploader-old.md: watcher events and filters, video recognition, what happens on errors, search orders, hidden and recursive search
  - [x] closest-path rule (GetDifference), default template, duplicate check against queue and archive, ignore rules, move after upload (collision numbering)
  - [x] end actions, wait-for-programs (ProcessList), start-times dialog, archive operations
  - [x] taskbar progress behavior

- [x] **A6 Template language, scripts, scheduling**
  Depends: A1 | Read: LF, spec/04-technical-requirements.md (Scripting), ADD sections 1, 2
  - [x] analysis/06-templates-scripts-old.md: every template field and where it is evaluated, placeholder syntax, constants, standard functions, preparation and cleanup scripts, extra assemblies, planned videos, validation
  - [x] publish scheduling: PublishTimeCalculator rules, next upload suggestion, start dates, private override, with worked examples taken from the code
  - [x] which information scripts receive, and what happens on errors today

- [x] **A7 Notifications, updater, playlist service**
  Depends: A1 | Read: LF, ADD sections 6, 7, 10
  - [x] analysis/07-notifications-updater-playlistservice-old.md: notification events and settings per template, desktop and mail behavior, German mail texts
  - [x] Updater (Automatic Update): how it works in detail (release source, version check, download, install, helper executable, release notes, settings, error handling)
  - [x] playlist service: what it does, so a port can be designed (no implementation)

- [x] **A8 Data and German texts**
  Depends: A1 | Read: LF, spec/11-data-storage.md, spec/12-i18n.md
  - [x] analysis/08-data-and-texts.md: inventory of all JSON files with a proposed relational schema (accounts, templates, paths, jobs, archive, resume state, planned videos, notification settings, playlists, categories, languages, settings)
  - [x] inventory of all user-visible German texts (including mail texts) with a proposed key scheme

- [x] **A9 Architecture proposal and open questions**
  Depends: A1-A8 | Read: spec/04, 09, 10, 14, 16 and analysis/*
  Gate: stop
  - [x] analysis/09-architecture.md: .NET to JVM mapping (including a replacement for each NuGet package), package and Maven module split, run mode concept, how the StandardUploader fits, test strategy, risks
  - [x] first draft test lists for B2 and B3
  - [x] docs/SPEC-CHANGES.md: every difference between the legacy source and docs/spec or ADD
  - [x] docs/QUESTIONS.md: remaining open questions (account versus channel, language default, license, CLI and remote-control questions, OAuth without browser, remote file browsing, StandardUploader packaging, safety-rescan misses, Updater release source, per-OS install approach and download verification)

## Phase B: Skeleton

- [x] **B1 Repository and build skeleton**
  Depends: A9 and its questions answered | Read: spec/04, spec/13-packaging.md, analysis/09-architecture.md
  - [x] adapt the existing generated Spring Initializr skeleton (groupId ink.stroh, artifactId stfu-ok, root package ink.stroh.stfuok), do not regenerate it
  - [x] pom.xml: remove spring-boot-devtools and the empty license, developer and scm elements, then apply the module split from A9
  - [x] JDK 25 is decided (DECISIONS.md): set java.version to 25, verify that Spring Boot, Kotlin, JavaFX and the other planned libraries run on it, record the versions
  - [x] check the new JDK 25 warnings for restricted methods (native libraries such as the SQLite driver, native access) and list the --enable-native-access flags needed for development and for the packaged builds
  - [x] .gitattributes (LF for sources and shell scripts, CRLF for .bat, binary markers), README skeleton
  - [x] the generated contextLoads test counts as an integration test, not a unit test (see B4)
  - [x] LICENSE only if DECISIONS.md names one (DEC Q5: none for now, no file)

- [x] **B2 Walking skeleton**
  Depends: B1 | Read: spec/04, spec/10-future-cli.md (rule 2), spec/14-tdd-method.md | Gate: test list
  - [x] acceptance test: one trivial use case through an inbound port with an in-memory outbound adapter
  - [x] run mode concept (desktop only) and a main entry that forwards all arguments

- [x] **B3 Architecture tests**
  Depends: B2 | Read: spec/04, spec/09 (rules 2, 14), spec/10 (rule 15)
  - [x] one rule per cycle: core free of frameworks; controllers only use inbound ports and view models; no UI types in ports; no console types in core; YouTube library types only in the YouTube adapter; no static holder of the current account; no secrets in logs

- [x] **B4 CI and test separation**
  Depends: B2 | Read: spec/13-packaging.md, spec/14-tdd-method.md
  - [x] Maven: unit tests (Surefire) separate from integration tests (Failsafe or profile)
  - [x] CI workflow file running unit tests on Windows, Linux, macOS (workflow file only)

- [x] **B5 Headless startup and test adapter**
  Depends: B2 | Read: spec/09 (rule 14), spec/10 (rule 2)
  - [x] display-less startup test (java.awt.headless=true, fake outbound adapters)
  - [x] test-only headless inbound adapter that drives use cases (following events moves to C2, DEC Q21)

## Phase C: Core (fakes only, no real I/O)

- [x] **C1 Account model and single-account policy**
  Depends: B3 | Read: spec/06-accounts.md
  - [x] Account with identifier, single-account policy in exactly one component
  - [x] templates and queue entries carry the account identifier
  - [x] test fixtures with TWO fake accounts

- [x] **C2 Results, errors, events, caller context**
  Depends: B3 | Read: spec/09 (rules 2-4, 6, 8, 9), spec/10 (rules 5, 9)
  - [x] result and error types with stable codes, categories and message keys
  - [x] event port: several subscribers, ordered per entity, snapshot query, throttled progress
  - [x] caller context and permission tags enforced in one place
  - [x] headless test client (B5) follows events through the event port (DEC Q21)

- [x] **C3a Queue and job states** (split from C3, DEC Q22h)
  Depends: C1, C2 | Read: spec/05 (resume states), spec/09 (rules 4, 7), ADD sections 3, 5, analysis/04, analysis/05 | Gate: test list
  - [x] job states of the old app plus resume-related states
  - [x] versions for optimistic concurrency, idempotent queueing, filtered and paged queries
  - [x] explicit commands: pause, continue, cancel, retry, skip (plus unskip, reset, remove, DEC Q22c)

- [x] **C3b Archive** (split from C3, DEC Q22h)
  Depends: C3a | Read: ADD section 3, analysis/04, analysis/05, DEC | Gate: test list
  - [x] archive of registered jobs with its operations (delete, move back to queue)
  - [x] successful entries archived when they finish (SC7)
  - [x] adding files to the archive by hand (DEC Q23, Q24)

- [x] **C4 Templates and template selection**
  Depends: C1 | Read: ADD section 4, analysis/05, analysis/06 (template model, DEC Q25), DEC | Gate: test list
  - [x] template model with all fields found in A6 (data only)
  - [x] closest-path selection with the old distance rule, per-directory settings, empty default template when none matches
  - [x] owning account derived from the template

- [x] **C5a AutoUploader scan, filters, duplicates** (split from C5, DEC Q29a)
  Depends: C3b, C4 | Read: spec/07-autouploader.md (Behavior), ADD section 3, analysis/05 | Gate: test list
  - [x] one scan routine, initial scan, filters, hidden and recursive search, search orders
  - [x] ignore rules (underscore prefix, ignore path, not-to-upload list)
  - [x] duplicate protection by path against queue and archive
  - [x] mark all videos of a directory as uploaded (old W8, DEC Q24f)

- [x] **C5b Readiness and change events** (split from C5, DEC Q29a)
  Depends: C5a | Read: spec/07-autouploader.md (Behavior), analysis/05, DEC | Gate: test list
  - [x] readiness and stability check (injected clock and scheduler), ignore list for temporary and partial files
  - [x] change events (created, modified, moved, deleted) and debouncing, each file processed once

- [x] **C6a Directory modes** (split from C6, DEC Q31i)
  Depends: C5b | Read: spec/07-autouploader.md (Fallback, Safety rescan) | Gate: test list
  - [x] per-directory mode state machine (native, polling, unavailable) and retry of native

- [x] **C6b Safety rescan** (split from C6, DEC Q31i; test list accepted with C6a)
  Depends: C6a | Read: spec/07-autouploader.md (Fallback, Safety rescan)
  - [x] safety rescan: interval, off switch, overflow trigger, staggering, one scan per directory at a time, miss counter and warning

- [x] **C7 Upload pipeline and retry**
  Depends: C3b | Read: spec/05 (Uploads), spec/06 (rules 7, 8), ADD section 5, analysis/04 | Gate: test list
  - [x] pipeline of steps (video, thumbnail, playlist, playlist service disabled, change details) with a fake upload port
  - [x] per-step retry (attempts and wait as constants), progress resets the counter
  - [x] quota-reached wait with an explicit time zone and random delay (injected clock)
  - [x] failure isolation between two accounts, pause, continue, cancel
  - [x] editing a job re-runs the affected steps

- [x] **C8 Resume logic**
  Depends: C7 | Read: spec/05 (Resuming), analysis/04 | Gate: test list
  - [x] resume handle persisted through a port, confirmed bytes, file fingerprint
  - [x] changed file or expired session restarts cleanly, finished-but-result-lost completes the entry
  - [x] never resume the same upload twice

- [x] **C6c Overflow rescans are not misses** (DEC Q32 b)
  Depends: C6b, C8 | Read: spec/07-autouploader.md (Fallback, Safety rescan)
  - [x] files found by an overflow rescan are logged and counted for diagnostics but do not count toward the switch to polling

- [x] **C9 Bandwidth limit**
  Depends: C7 | Read: ADD section 5, analysis/04
  - [x] setting and validation, passed as a plain number through the upload port, global or per job as found in A4

- [x] **C10 Template language and script use case**
  Depends: C4 | Read: ADD section 1, analysis/06 | Gate: test list
  - [x] parser for <field> placeholders and <<< >>> blocks (plain core logic, script execution behind a port)
  - [x] constants, planned videos, preparation and cleanup script hooks, extra JAR list as data
  - [x] errors and timeouts give an empty result plus a log entry that explains the problem, never stopping the watcher
  - [x] scripts receive only the defined information and never credentials

- [x] **C10b Move back fills the details** (DEC Q40)
  Depends: C10 | Read: DEC Q40, analysis/05 (template selection)
  - [x] a manually archived video moved back gets its template by path and is queued with its details; a templated one gets none again

- [x] **C9b Bandwidth limit minimum** (DEC Q41)
  Depends: C9 | Read: DEC Q41
  - [x] a limit below 1 byte per second is set as 1 instead of being refused

- [x] **C11 Publish scheduling**
  Depends: C4 | Read: ADD section 2, analysis/06 | Gate: test list
  - [x] calculator with injected clock and explicit time zone, characterization tests from the examples of A6
  - [x] next upload suggestion, skip days, start dates, private override, daylight saving boundaries

- [x] **C12 Post-upload actions**
  Depends: C3b, C10 | Read: ADD section 3, analysis/05
  - [x] move after upload with numbered name on collision, failures logged and not failing the job
  - [x] cleanup script hook and completed-action trigger

- [x] **C13 Run control**
  Depends: C7 | Read: ADD section 8, analysis/05 | Gate: test list
  - [x] end actions, wait-for-programs, start times, behind ports (system power, process watcher) with fakes
  - [x] use cases to start, stop, finish-then-stop the upload routine

- [x] **C13b Missing video file**
  Depends: C13 | Read: DECISIONS Q48
  - [x] a job whose file is missing at its turn becomes ERROR (VIDEO_FILE_MISSING) and no longer holds back the end of a run

- [x] **C14 Notifications core**
  Depends: C2, C4 | Read: ADD section 7, analysis/07
  - [x] four events, per-template settings, notification service behind ports, failures never affect uploads

- [x] **C15 Playlists core**
  Depends: C7 | Read: ADD section 6, analysis/03, analysis/07
  - [x] playlist model, add-to-playlist step, playlist-service port and disabled step (no adapter)

- [x] **C16 Taskbar progress service**
  Depends: C2, C7 | Read: spec/08-taskbar.md
  - [x] overall progress, states, throttling, clearing, tested with a fake port

- [x] **C17 Manual upload use cases (StandardUploader)**
  Depends: C7, A9 | Read: ADD section 9, analysis/02, analysis/09-architecture.md | Gate: test list
  - [x] use cases for adding a video by hand, editing details and starting uploads, as found in A2

- [x] **C18 Updater use cases**
  Depends: C2, A9 | Read: ADD section 10, analysis/07, analysis/09-architecture.md | Gate: test list
  - [x] ports with plain types: release source (latest version, release notes, download location) and update installer
  - [x] use cases: check for updates, download and verify, install and restart, show release notes after an update
  - [x] version comparison, settings (check at startup, interval), error handling, all with fakes
  - [x] failures never affect uploads, nothing installs during a running upload unless the user chooses to

## Phase D: Persistence

- [x] **D1 SQLite and Flyway**
  Depends: C3b, C4 | Read: spec/11-data-storage.md, spec/06 (rule 5), analysis/08 | Gate: test list
  - [x] data access technology chosen and justified (record in DEC)
  - [x] schema v1 in db/migration/sqlite covering templates, paths, jobs, archive, planned videos, settings, notification settings, playlists, categories, languages
  - [x] repository contract tests, account scoping
  - [x] resume state written in transactions, file-based check at startup, restart test, backup before migration

- [x] **D2 PostgreSQL**
  Depends: D1 | Read: spec/11-data-storage.md
  - [x] db/migration/postgresql with an equivalent schema, same contract tests via Testcontainers
  - [x] database selection in config, clear connection errors, sample docker-compose.yml

- [x] **D3 Export and settings**
  Depends: D1 | Read: spec/11-data-storage.md
  - [x] JSON export without secrets and resume handles, settings storage
  - [x] docs only: proposals for importing the old JSON files (tokens are never imported) and the SQLite to PostgreSQL move

## Phase E: Adapters

- [x] **E1 Kotlin script runtime**
  Depends: C10 | Read: spec/04 (Scripting), ADD section 1, analysis/06 | Gate: test list
  - [x] script definition, built-in functions, constants, compile cache, timeout, compile errors
  - [x] extra JARs loaded from the configured list, sandbox approach and its limits documented

- [x] **E2 Credential store**
  Depends: C1 | Read: spec/06 (rule 4)
  - [x] port contract, OS secure storage adapter, encrypted file fallback, clear message when unavailable

- [x] **E3 YouTube authorization**
  Depends: E2 | Read: spec/05 (Library, Authorization, Errors, Network, Dependencies), ADD section 7 | Gate: test list
  - [x] library setup and dependency convergence with Spring Boot, pinned versions
  - [x] desktop OAuth flow with a local receiver, DataStore backed by the credential port, error mapping, proxy and timeouts
  - [x] scopes for YouTube and for sending mail; check Google's current rules for the mail permission and for apps in testing mode, document the impact

- [x] **E4a YouTube video upload**
  Depends: E3, C7 | Read: spec/05 (Uploads), analysis/03, analysis/04 | Gate: test list (accepted, DEC B1-B4)
  - [x] insert flags and "made for kids" in the core, migration V2, Rejected outcome
  - [x] upload with every field and option the old app sets, chunks, progress mapping, bandwidth limit, cancel, error mapping, mock transport tests
  - [x] upload port contract, core executor and app wiring

- [x] **E4b YouTube video details**
  Depends: E4a | Read: spec/05 (Uploads), analysis/03, analysis/04 | Gate: none (list accepted with E4a, DEC B1)
  - [x] changed-field set on the entry, details step reads the video and sends only changed fields (SC17), mock transport tests
  - [x] optional real-API test in a Maven profile, never in CI

- [x] **E5 YouTube resume**
  Depends: E4b, C8 | Read: spec/05 (Resuming), analysis/04 | Gate: test list
  - [x] opaque resume handle, status check and continuation, restart cases, finished-on-server detection

- [x] **E5b Stable script timeout tests**
  Depends: E5 | Read: DEC Q84 | Gate: test list
  - [x] list every test whose result depends on machine speed, with its cause (seen after E5: KotlinScriptPortTest.aTimeoutBelowOneSecondIsRaisedToOneSecond 3 of about 15 runs and ExtraJarsTest.theCompilerGetsTheCopiesOnly once time out under load; the timeout includes compiling, DEC Q84, and each session starts its own compiler)
  - [x] make them deterministic without weakening what they prove (no longer waits, no test removed or disabled)
  - [x] evidence: the script adapter's tests pass 10 times in a row while the machine is busy, the full mvn clean verify passes

- [x] **E6a YouTube playlists** (E6 split in three; Q102)
  Depends: E4b, C15 | Read: ADD section 6, analysis/03
  - [x] playlist listing adapter (PlaylistSourcePort, all pages), add-to-playlist step in the upload port

- [x] **E6b Thumbnails** (Q103-Q105, SC2)
  Depends: E4b | Read: ADD section 5, analysis/03
  - [x] thumbnail check (format, size) and thumbnail upload step with the bandwidth limit
  - [x] thumbnail preview loading and scaling for display and mail (library chosen and justified)

- [x] **E6c Categories and languages** (Q106)
  Depends: E4b | Read: ADD section 5, analysis/03
  - [x] category and language listing adapter, account cache and use cases

- [x] **E7 Mail notifications (Gmail)**
  Depends: E3, C14 | Read: ADD section 7, analysis/07
  - [x] Gmail API adapter sending as the user, German mail texts from bundles, failures only logged

- [x] **E8 Desktop notifications**
  Depends: C14 | Read: ADD section 7, analysis/07 | Gate: test list
  - [x] cross-platform approach compared and justified, no-op fallback, contract tests, manual checklist in README

- [x] **E9 File system adapter and polling on real directories** (DEC Q113)
  Depends: C6b | Read: spec/07-autouploader.md (Architecture, Tests)
  - [x] java.nio FileSystemPort adapter with its contract on real temporary directories, AutoUploader polling IT on real directories, DirectoryChangeSource contract for E10

- [x] **E10 Native directory sources** (DEC F1-F8)
  Depends: E9 | Read: spec/07-autouploader.md (Native mechanisms) | Gate: test list
  - [x] per-OS behavior verified (not assumed), recursive watching, selection and fallback component
  - [x] wrapper that drops events proving the safety rescan end to end

- [x] **E11 Taskbar adapters** (DEC G1-G8)
  Depends: C16 | Read: spec/08-taskbar.md | Gate: test list
  - [x] Windows, macOS, Linux and no-op adapters, contract tests, manual verification checklist in README

- [x] **E12 System power and process watcher adapters** (DEC H1-H8)
  Depends: C13 | Read: ADD section 8, analysis/05 | Gate: test list
  - [x] shutdown, standby or other end actions on Windows, macOS, Linux (verified per OS, safe fallback), process watcher, contract tests, manual checklist

- [x] **E12b Custom end actions: run a command line or a script** (owner request 2026-12-13, Q114-Q121, DEC I1-I8)
  Depends: E12 | Read: ADD section 8, analysis/05 (3.1) | Gate: test list
  - [x] core: two more end actions with their command or script path, checks and logging
  - [x] adapter: run them per OS (Windows, macOS, Linux), contract tests, manual checklist

- [x] **E13a Updater adapters** (DEC Q122-Q131, J1-J8)
  Depends: C18 | Read: ADD section 10, analysis/07, spec/13-packaging.md | Gate: test list
  - [x] release source adapter as decided in A9, no credentials or keys in the repository
  - [x] download with integrity check (checksum or signature as decided)
  - [x] per-OS installation approach including a helper process where needed, safe manual fallback (tested against fakes and temporary folders)
  - [x] manual verification checklist in README

## Phase F: UI

- [x] **F1 UI foundation** (DEC Q132-Q138)
  Depends: B5, D3 | Read: spec/04 (UI), spec/12-i18n.md
  - [x] Swing host with JFXPanel, FXMLLoader with Spring controller factory, ResourceBundle message source
  - [x] i18n quality checks (missing keys, FXML text, load every view with a test locale)

- [x] **F1b App start outside the tests** (owner request 2026-12-13, DEC K2, L1-L4)
  Depends: F1 | Read: DEC (Q31h, K2) | Gate: test list
  - [x] production SchedulerPort adapter (delayed tasks, cancel, results on the core executor as in Q31h), contract test for the port shared with the fake
  - [x] PathRules for the running OS (Windows, macOS, Linux)
  - [x] a startup IT without the test fakes proves the context starts; a further missing production bean found there is wired, or asked in QUESTIONS.md

- [x] **F2 Upload queue view and custom component** (DEC Q139-Q144, M1-M4)
  Depends: F1, C3b | Read: spec/04 (UI lists and components), analysis/02 | Gate: test list
  - [x] video upload item as fx:root component, view models, ListView cell factory, async thumbnails, step and state display

- [x] **F2b Queue order** (DEC Q142, N1-N6)
  Depends: F2 | Read: DEC Q142, analysis/02 (C2) | Gate: test list
  - [x] queue position (migrations for SQLite and PostgreSQL), QueuePort.move up or down, the list and the upload routine follow it
  - [x] "Nach oben schieben" / "Nach unten schieben" in the upload item's menu

- [x] **F3a Account views** (DEC Q145-Q148, O1-O7)
  Depends: F1, E3 | Read: spec/06 (rule 12), analysis/02 | Gate: test list
  - [x] menu bar with the account entries, sign-in dialog for the channel and the mail login, sign-out, status bar

- [x] **F3b Settings view** (DEC Q149-Q151, P1-P7)
  Depends: F3a, C6 | Read: spec/07 (UI), analysis/02 | Gate: test list
  - [x] settings port, settings dialog for polling, safety rescan, stability, ignore patterns, default "made for kids" for new templates (DEC B3)

- [x] **F3c Speed limit controls** (DEC Q152, S1-S4)
  Depends: F2, C9 | Read: analysis/02 | Gate: test list
  - [x] speed limit controls in the queue tab, applied at once

- [x] **F4 Paths (AutoUploader) management view** (DEC Q154-Q165, T1-T8)
  Depends: F1, C6 | Read: spec/07 (UI), analysis/02 | Gate: test list
  - [x] add, edit, remove, enable, order, filters, search options, assign the template, show monitoring mode and last file

- [x] **F5 Templates view and script editor** (DEC Q166-Q180)
  Depends: F1, E1 | Read: ADD section 1, analysis/02, analysis/06 | Gate: test list
  - [x] template editor with all fields ("made for kids" yes/no, new templates take the global default, DEC B3), expression validation, planned videos
  - [x] script editor with syntax highlighting (library proposed and approved first), extra JAR list

- [x] **F6 Scheduling views** (DEC Q181-Q188)
  Depends: F5, C11 | Read: ADD section 2, analysis/02 | Gate: test list
  - [x] publish times editor, start-times dialog

- [x] **F7 Playlists and notifications views** (DEC Q189-Q197)
  Depends: F5, C14, C15 | Read: ADD sections 6, 7, analysis/02 | Gate: test list
  - [x] playlist selection per template, notification settings per template

- [x] **F8 Archive and ignore views** (DEC Q198-Q204, test list docs/test-lists/F8.md)
  Depends: F2, C3b | Read: ADD section 3, analysis/02 | Gate: test list
  - [x] archive entries keep the video title (core, migrations, export)
  - [x] archive tab with paging, add, delete and move back, not-to-upload list

- [x] **F9 Run control views** (DEC Q205-Q214, U1-U6, test list docs/test-lists/F9.md)
  Depends: F2, C13 | Read: ADD section 8, analysis/02 | Gate: test list
  - [x] core: separate start and stop of the AutoUploader and the queue, end action changes during a run
  - [x] end action selection, wait-for-programs selection, start and stop

- [x] **F9b End actions "Befehl ausführen" and "Skript ausführen" in the UI** (DEC Q207)
  Depends: F9, E12b | Read: DEC Q114-Q121, I1-I8, Q207 | Gate: test list (docs/test-lists/F9b.md)
  - [x] both choices in "Am Ende:" and their settings (command line, script, close-the-app flags) in the settings dialog

- [x] **F10a Video details editor (C3)** (DEC Q215, Q221-Q223, test list docs/test-lists/F10a.md)
  Depends: F7 | Read: analysis/02 (C3), DEC Q215-Q223 | Gate: test list
  - [x] VideoDetailsEditor fx:root component with its model, for W3 and W5

- [x] **F10b Add-videos dialog (W3, W4) and queue "+"** (DEC Q1, Q56-Q59, Q215-Q223, test list docs/test-lists/F10b.md)
  Depends: F10a, C17 | Read: analysis/02 (W3, W4), DEC Q215-Q223 | Gate: test list
  - [x] the manual upload window as decided in A9 (Q1)

- [x] **F10c "Details bearbeiten" (W5) and queue "x"** (DEC Q215-Q223, test list docs/test-lists/F10c.md)
  Depends: F10a | Read: analysis/02 (W5, C2), DEC Q215-Q223 | Gate: test list
  - [x] edit dialog for queued videos, core clear and the "x" button

- [x] **F11 Updater views**
  Depends: F1, C18 | Read: ADD section 10, analysis/02, analysis/07 | Gate: test list (docs/test-lists/F11.md)
  - [x] update available and download progress views, release notes dialog after an update, settings for the Updater

- [x] **F12 Remaining windows: closing, help menu, one instance, background** (DEC Q225-Q232, X2, Y1)
  Depends: F2-F11 | Read: analysis/02 (W1, U47, U48), ADD section 11, DEC Q225-Q232, X2 | Gate: test list (docs/test-lists/F12.md, accepted)
  - [x] "Beenden" asks while uploads run, "Logverzeichnis öffnen"
  - [x] one instance; a new start shows the running app
  - [x] closing the window keeps the app running

- [x] **F15 Script editor autocompletion** (owner request 2026-12-18, ADD section 1)
  Depends: F5 | Read: ADD section 1, DEC X1, Q233-Q236 | Gate: test list (docs/test-lists/F15.md, accepted)
  - [x] basic completion in the script editor and the code blocks, as decided before the test list

- [x] **F13 English and the language selection** (DEC Q137, Q153, X3, Q239-Q245, Y1)
  Depends: F11 | Read: DEC Q137, X3, Q239-Q245 | Gate: test list (docs/test-lists/F13.md, accepted)
  - [x] English bundles of every module, kept complete by the i18n checks
  - [x] language selection stored in the settings

- [x] **F14 Template recycle bin** (owner request 2026-12-17, DEC Q168, Q175-Q180)
  Depends: F5 | Read: DEC Q168, Q175-Q180, Q237-Q238 | Gate: test list (docs/test-lists/F14.md, accepted)
  - [x] view of the removed templates, restore, and what Q175-Q180 decide for final deletion

- [x] **F16 Live language change** (owner request 2026-12-18, DEC X5)
  Depends: F13 | Read: DEC Q137, X3, X5, Q241-Q243, Q246-Q250 | Gate: test list (docs/test-lists/F16.md)
  - [x] a new language applies at "Speichern" without a restart
  - [x] every adapter with texts reads the current language

- [x] **F17 Upload and queue fixes** (owner review 2026-12-19, DEC X6)
  Depends: F16 | Read: DEC SC7, Q22h, Q34c, Q106, X6, Q251-Q255 | Gate: test list (docs/test-lists/F17.md)
  - [x] upload progress at least once per second
  - [x] resume data in its own table: progress never changes the entry's version
  - [x] a successful upload stays in the queue and can still be edited
  - [x] categories and languages reloaded at every start

- [x] **F18 UI revamp** (owner review 2026-12-19, DEC X6)
  Depends: F17 | Read: DEC X6, Q256-Q259, legacy-csharp/ XAML layouts | Gate: test list (docs/test-lists/F18.md)
  - [x] one stylesheet: distance to the window edges and fixed gaps everywhere, as in the old app
  - [x] run controls: start and stop exclusive
  - [x] templates window: same-size buttons, tab content with a border, variables as a table, system functions as read-only Kotlin
  - [x] settings dialog: distance to the edges, groups left-aligned

## Phase PS: Playlist service (owner request 2026-12-19, DEC X7, X9; answers: DEC "Answers in PS1")

Three parts (Q302): the headless service stfu-ok-playlistservice (any machine that can run a service, X9), the
window as a client component (opened by stfu-ok's menu entry), and the small control program "STFU-OK
Playlistservice". The draft split of Q301 is kept; PS7 is split in three for the control program (Q302) and the
service setup (Q304, Q310) became PS9 apart from the delivery (PS10).

- [x] **PS1 Analysis and questions** Depends: F18 | Read: DEC QL5, X7, legacy-playlistservice/ | Gate: stop
  - [x] docs/analysis/15-playlistservice-old.md: what the old service does, its API, task run, defects
  - [x] questions Q272-Q311 answered (DEC "Answers in PS1", X9); CLAUDE.md covers legacy-playlistservice/ (Q299)
  - [x] PS2-PS10 planned
- [x] **PS2 Service core** Depends: PS1 | Read: analysis/15, DEC "Answers in PS1" | Gate: test list (docs/test-lists/PS2.md)
  - [x] new module stfu-ok-playlistservice-core (no framework, Q292), covered by the architecture tests
  - [x] channels and tasks (video, playlist, time, state Open/Done/Failed, attempts, last error); ports for
        YouTube, repositories, token store, clock and failure events (Q297)
  - [x] publication rule (Q282: only "public" counts; scheduled: publishAt + 10 s; else every hour; Failed after
        30 days), duplicates count as done (Q284)
  - [x] errors (Q283: temporary 1, 5, 15, 60 min then hourly up to 7 days; quota waits for the reset; permanent
        fails at once; revoked sign-in: channel needs sign-in, its tasks wait); "Erneut versuchen" and saving an
        edit reset the attempts (Q286)
  - [x] scheduling with an injected clock: the next due task, due tasks at start (Q300)
  - [x] use cases for the API: channels (link with code + PKCE verifier, unlink), tasks (list with filters,
        create, edit, delete, retry; Q285), playlists of a channel (Q287)
  - [x] characterization tests from analysis/15, every deliberate difference flagged
- [x] **PS3 Service persistence** Depends: PS2 | Read: DEC Q290, Q291, Q296, Q311 | Gate: test list (docs/test-lists/PS3.md)
  - [x] own database in the instance folder: SQLite default, PostgreSQL optional, Flyway per vendor (Q290);
        repository contract tests
  - [x] token store: the OS credential store where the running account can reach it, else an owner-only token
        file (Q291, Q311); no import of the old Derby data (Q296)
- [x] **PS4 Service YouTube adapter** Depends: PS2 | Read: DEC Q279, Q280, Q283, Q284 | Gate: test list
  - [x] video status, playlist and the channel's playlists, duplicate check, add to playlist; errors classified
        as temporary, quota, permanent, revoked (Q283)
  - [x] code exchange (code, PKCE verifier, redirect URI) and refresh with the service's own client data, scope
        "youtube" only (Q279, Q280); tokens never logged
- [x] **PS5 Service app and API** Depends: PS3, PS4 | Read: DEC Q274-Q278, Q295, Q298, Q300, Q302, Q307-Q309 | Gate: test list
  - [x] module stfu-ok-playlistservice-app: headless Spring Boot web app (Q276), never a window or tray (Q302),
        runs in the foreground (Q304); one instance per instance folder (Q274); logs in the instance folder
  - [x] settings file in the instance folder, overridden by start arguments and environment variables (Q309);
        listens on localhost by default, "von anderen Computern erreichbar" opt-in (Q308)
  - [x] HTTP API /api/v1 with JSON (Q275) for the PS2 use cases, plus version (Q295) and the settings that may
        change while running (Q309)
  - [x] HTTPS: own certificate when given (PEM or keystore), else a self-signed one created at first start (Q277,
        Q307); access key created at first start in an owner-only file, never logged, renewable (Q278)
- [x] **PS6 Client** Depends: PS5 | Read: DEC Q275, Q277, Q278, Q292, Q295, Q307 | Gate: test list (docs/test-lists/PS6.md)
  - [x] shared module (API types and an HTTP client on java.net.http, Q292) behind a client port
  - [x] trust: a certificate the system trusts, else trust on first use with the remembered fingerprint, a
        changed certificate refused with a warning (Q277, Q307); access key; API version check (Q295)
  - [x] contract tests of the client port against the real server
- [x] **PS7a Playlist service window** Depends: PS6 | Read: DEC Q272, Q279, Q285-Q287, Q309 | Gate: test list (docs/test-lists/PS7a.md)
  - [x] fx:root component in FXML, texts from bundles (German, English): status line, tab "Kanäle" (sign-in from
        the desktop, Q279; unlink), tab "Aufgaben" (filters, table, new, edit, delete, retry), task dialog with the
        channel's playlists or a link/id, service settings through the API (Q309)
- [x] **PS7b stfu-ok integration** Depends: PS7a | Read: DEC Q272, Q289, Q306 | Gate: test list (docs/test-lists/PS7b.md, accepted)
  - [x] menu entry that opens the window inside stfu-ok; settings group "Playlistservice" (on/off, address,
        access key in the credential store, remembered certificate, "Verbindung testen"); "nicht eingerichtet"
        state with a button to the settings (Q289); the service-setup question (Q306) moved to PS9 (PS7b P10)
- [x] **PS7c Control program** Depends: PS7a | Read: DEC Q298, Q302, Q303, Q306, X8 | Gate: test list (docs/test-lists/PS7c.md, accepted; Q312-Q320)
  - [x] "STFU-OK Playlistservice": one instance, the window, tray icon, start with the login (setting), desktop
        notification of failed tasks (Q303), state, start and stop of a service on this computer, log folder
- [x] **PS8 Upload step in stfu-ok** Depends: PS6, PS7b | Read: DEC Q281, Q288, Q254 | Gate: test list (docs/test-lists/PS8.md, accepted; Q321-Q323)
  - [x] per template one playlist and "direkt nach dem Upload" or "über den Playlistservice" (Q288); the
        service account found by channel id, playlistServiceAccountId dropped by a migration (Q281)
  - [x] the PLAYLIST_SERVICE step creates the task (publishAt or now), keeps its id with the queue entry,
        updates it when playlist or publication time change (Q254), fails and retries like every step
  - [x] the old PlaylistScheduleService port and PlaylistServiceSettings replaced by the PS6 client port
- [x] **PS9a User service** (owner 2026-12-25: PS9 split, Q324 a) Depends: PS5, PS7c | Read: DEC Q293, Q304, Q306, Q310, Q311, Q324-Q329 | Gate: test list (docs/test-lists/PS9.md items 1-24, accepted)
  - [x] the question in the terminal of a service started by hand, in the control program and in stfu-ok's window
        (Q306), "Nicht mehr fragen" stored in the service settings; user service per OS (systemd user unit with the
        lingering offer, LaunchAgent, Task Scheduler task at log-on); start and stop through the manager
- [x] **PS9b System service** Depends: PS9a | Read: DEC Q304, Q310, Q311, Q327 | Gate: test list (docs/test-lists/PS9.md items 25-40, accepted)
  - [x] system service with an admin prompt (Q310): pkexec or sudo and /etc/systemd/system, the macOS password
        dialog and a LaunchDaemon, UAC and a task at system start (S4U, Q327); runs as the user who set it up
        (Q311); "Systemdienst" in the question; switch and remove from the control program
- [x] **PS10 Delivery and server guide** Depends: PS9b | Read: DEC Q293-Q295, Q304, Q305, Q311 | Gate: test list
  - [x] stfu-ok-playlistservice.jar built and released with stfu-ok (same version, Q295), and the control
        program's start entry in the desktop packages (Q293); PS10 writes the release-named JARs to
        target/release/, the release and the start entry follow in G1-G3 and G6 (Q330 a)
  - [x] server guide: the JAR on any machine with Java 25, other init systems (OpenRC, runit, s6, dinit, SysV,
        FreeBSD rc.d) with ready files, a dedicated account "stfu-ok-playlistservice" (Q311), certificates and
        reverse proxies (Q307), a Dockerfile (Q305)
  - [x] updates: the control program uses the Automatic Update, the service only reports a new version (Q294);
        both come with E13b (Q331 a), the guide describes updating the service by hand
- [x] **PS11 The control program starts the service** (owner request 2026-12-29) Depends: PS10 | Read: DEC Q313-Q320,
      docs/test-lists/PS7c.md, docs/test-lists/PS11.md | Gate: test list
  - [x] a checkbox in the control program's settings (off by default): when the window opens, it checks whether
        the service on this computer runs and starts it if not, as "Starten" does; closing the window or "Beenden"
        never stops the service; README (DEC "Answers before PS11")

## Phase KB: Keyboard control and UI overhaul (owner request 2026-12-19, DEC X7)

- [x] **KB1 Shortcut concept** Depends: PS10 | Read: DEC X7, Q260-Q262 | Gate: test list (docs/test-lists/KB1.md)
  - [x] docs/analysis/12-shortcuts.md: one table of every command of every window with its shortcut, only keys a
        terminal can deliver too (for the later CLI, the same keys); the owner accepts it before KB2
- [x] **KB2 Main window menu and shortcuts** Depends: KB1 | Read: DEC Q260-Q262, docs/analysis/12-shortcuts.md | Gate: test list
  - [x] the global menu reworked; every command of the main window reachable by its shortcut
  - [x] the run controls: "Am Ende" as a group of its own beside the start/stop groups (owner review)
- [x] **KB3 Keyboard control of every other window** Depends: KB2 | Read: docs/analysis/12-shortcuts.md, DEC Q340-Q344 | Gate: test list (docs/test-lists/KB3.md; one step, not split, owner 2026-12-26)
  - [x] every dialog and window fully usable without a mouse: focus order, shortcuts, Enter and Esc, lists and tables
  - [x] every button with a shortcut shows it in its tooltip; "Hilfe / Support > Tastenkürzel" opens an overview of
        the shortcut table grouped by window (DEC Q340 a)
  - [x] a small menu bar in the templates window and in the playlist service window (DEC Q340 b)
  - [x] the yes/no questions that are hard to undo answer "Nein" on Enter and Esc (DEC Q341 a)
- [x] **KB4 Window details** Depends: KB2 | Read: DEC Q263, X8, Q271 | Gate: test list (docs/test-lists/KB4.md)
  - [x] the main window and the templates window start maximized
  - [x] the queue item: check whether the edit button sits lower than the status text, and align it
  - [x] a tray icon while the app runs in the background (X8): show the window, start/stop, quit
  - [x] where no tray icon can be seen, closing the window (except "Datei > Beenden") asks: run on in the
        background or quit (X8, Q271)

## Phase AC: Accessibility (owner request 2026-12-26, DEC X10)

- [x] **AC1 Accessibility requirements** Depends: KB3, KB4 | Read: DEC X10 | Gate: stop
  - [x] docs/analysis/16-accessibility.md: WCAG 2.2 AA as the checklist (DEC Q347-Q352), the requirements per
        criterion, the limits and the steps below; UI changes of later phases (for example YT3) follow its rules
- [x] **AC2 Accessibility facts** Depends: AC1 | Read: docs/analysis/16-accessibility.md, DEC Q348, Q349 | Gate: stop
  - [x] whether screen readers reach JavaFX content in the main window's JFXPanel, and JavaFX on Linux, with sources;
        if the JFXPanel hides it, a question to the owner (Q349 a)
  - [x] an automated check that lists every control without a spoken name, every colour pair under its contrast and
        every button under 24 x 24 pixels
- [x] **AC2b Taskbar progress on a JavaFX window** Depends: AC2 | Read: spec/08-taskbar.md, DEC G2, Q353 | Gate: test list
  - [x] the Windows taskbar progress (value and state) on the taskbar button of a JavaFX Stage, without java.awt and
        without a new dependency (for example the Windows taskbar interface through the JDK's foreign function API);
        the existing logic of WindowsTaskbarProgress and its tests stay; macOS and Linux do not change
- [x] **AC2c Main window and control program as JavaFX windows** Depends: AC2b | Read: docs/analysis/16-accessibility.md, DEC Q353 | Gate: test list
  - [x] the main window of stfu-ok and the window of the control program become JavaFX Stages (DEC Q353 b); everything
        the Swing host does today stays: size, position and maximized state, tray and closing, one instance and
        "show", scaling, the taskbar progress of AC2b
  - [x] the Swing host and what only it needed are removed; README updated
- [x] **AC3 Spoken names and announcements** Depends: AC2c | Read: docs/analysis/16-accessibility.md | Gate: test list
  - [x] WCAG 1.1.1, 1.3.1, 1.3.3, 2.4.6, 3.1.1, 3.3.1-3.3.3, 4.1.2, 4.1.3 in every window of stfu-ok and the control
        program; a test over every view keeps every control named
- [x] **AC4 Seeing** Depends: AC2 | Read: docs/analysis/16-accessibility.md, DEC Q351, Q352 | Gate: test list
  - [x] WCAG 1.4.1, 1.4.3, 1.4.4, 1.4.10, 1.4.11, 1.4.13, 2.4.7, 2.4.11, 2.5.8: contrast, 200 % system scaling, focus,
        target size; tests compute contrast and sizes
  - [x] a high contrast style that follows the system's high contrast setting (DEC Q352 a)
  - [x] every colour of both programs in one palette (stylesheets, the queue states, the script editor's highlighting),
        so that AC4b only adds a second one (DEC X11); the contrast tests check every palette
- [x] **AC4b Light and dark mode** Depends: AC4 | Read: docs/analysis/16-accessibility.md, DEC X11 | Gate: test list
  - [x] a dark palette for both programs, the script editor's highlighting included, passing the contrast tests of AC4
  - [x] the setting "Darstellung" ("Wie das System", "Hell", "Dunkel", "Hoher Kontrast") in both programs, stored with
        the UI settings; "Wie das System" follows the system's light or dark choice live; the system's high contrast
        (Windows) always wins; "Hoher Kontrast" on every system (DEC X11 changed)
- [x] **AC5 Screen reader check by hand** Depends: AC3, AC4, AC4b | Read: docs/analysis/16-accessibility.md, DEC Q350 | Gate: stop
  - [x] a checklist per window for NVDA or Narrator (Windows) and VoiceOver (macOS), with focus order and "on focus /
        on input" (WCAG 2.4.3, 3.2.1, 3.2.2); the owner runs it; the findings fixed with tests (first run without
        YouTube sign-in: K2; the full run is AC5b, DEC Q370)
  - [x] the texts of AC6 updated with what the check finds (AC6 comes first, owner 2026-12-28; K2 needed no change)
- [x] **AC6 Accessibility documents** Depends: AC4b | Read: docs/analysis/16-accessibility.md | Gate: test list
  - [x] the accessibility section of the README, and a note for the user guide (H1), with the limits (Linux, Q348):
        README "Accessibility (Barrierefreiheit)" and docs/accessibility-guide.md
- [x] **AC7 The release notes as Markdown** (DEC Q397; before CS7, owner 2026-12-31) Depends: CS7b |
      Read: DEC "Answer to Q397", Q224, Q243, Q245, docs/test-lists/CS7b.md (the item left out) | Gate: test list (docs/test-lists/AC7.md,
      accepted 2026-12-31)
  - [x] one Markdown file per language in the repository, part of the build and of the release assets instead of
        release-notes-<language>.html; read with commonmark-java
  - [x] "Neue Funktionen" and the update window show them in a read-only RichTextFX area; links by click and by
        Enter with the caret inside; a button opens the same file on GitHub in the system browser
  - [x] the WebView and javafx-web removed; the item of the CS7b checklist left out for Q397 added back; README

## Open bugs (found by the owner; when each is fixed is the owner's call)

BUG1 comes right after AC5 (owner 2026-12-28); AC5 is done (DEC Q370), so BUG1 is next.
BUG3, BUG4 and BUG5 (BUG5a, BUG5b) come before CS7a (owner 2026-12-29, DEC "Answers after CS7").

- [x] **BUG1 The tray icon does nothing on KDE Plasma** (owner 2026-12-28) Depends: AC5 | Read: DEC X8, Q271, Q345,
      docs/test-lists/KB4.md | Gate: stop
  - [x] seen by the owner: KDE Plasma 6.8.3, Wayland session; the stfu-ok tray icon is shown, but a right click
        opens no menu and a double click does not show the window again
  - [x] the cause on Plasma, the control program too: docs/test-lists/BUG1.md (no click reaches AWT's XEmbed icon
        through xembedsniproxy under Wayland; X11 session not checked)
  - [x] the ways to fix it as questions to the owner: Q371, answered (a); the fix is BUG1a and BUG1b
- [x] **BUG1a StatusNotifierItem tray icon on Linux** (DEC Q371) Depends: BUG1 | Read: DEC X8, Q271, Q371,
      docs/test-lists/BUG1.md, docs/test-lists/KB4.md | Gate: test list
  - [x] the icon as a StatusNotifierItem in stfu-desktop-tray (dbus-java 5.2.2): registered at the watcher, a click
        shows the window, registered again when the watcher comes back
  - [x] which tray: the StatusNotifierItem on Linux where a host is registered, else AWT; the visible-tray check of
        both programs asks the tray; README
- [x] **BUG1b The tray menu over com.canonical.dbusmenu** (DEC Q371, Q345) Depends: BUG1a | Read: DEC Q345, Q371,
      docs/test-lists/BUG1a.md | Gate: test list
  - [x] the menu of both programs on the StatusNotifierItem: its entries, enabling following the state, a click runs
        the entry, the menu updated when the state changes; README
- [x] **BUG2 The release JARs are never replaced** (owner 2026-12-29) Depends: PS10 | Read: the poms of
      stfu-ok-playlistservice-app and stfu-ok-playlistservice-control, both ReleaseJarIT | Gate: stop
  - [x] seen by the owner: target/release/stfu-ok-playlistservice-control.jar was the first build's copy (the old
        AWT tray, no click on Plasma); the `-exec.jar` next to it was current. The copy (maven-dependency-plugin
        `copy`) skips a snapshot unless it is newer, and every JAR carries the fixed date 1980-02-01
  - [x] both ReleaseJarITs check that the release JAR has the same bytes as the `-exec.jar`; the copy always
        overwrites; README
- [x] **BUG3 The menu bar names are still not read on Windows** (owner 2026-12-29, K2) Depends: — | Read:
      docs/test-lists/CS7.md (F1), docs/test-lists/AC5.md (K2) | Gate: stop
  - [x] seen by the owner: English Windows 11, Narrator, F10 in the main window: only "Menu", not "Datei", "Kanal",
        ...; the K2 fix of AC5 did not help there
  - [x] the likely cause (JavaFX sources, not seen on Windows): docs/test-lists/BUG3.md (our F10 opens the first
        menu's popup, which has no name); the ways to fix it and to show it works: Q379 (a), Q380 (a); the fix is
        BUG3a
- [x] **BUG3a Name the menus' popups** (DEC Q379 a, Q380 a, Q381 a-Q384 a) Depends: BUG3 | Read: docs/test-lists/BUG3.md,
      DEC "Answer during BUG3", docs/test-lists/AC5.md (K2) | Gate: test list
  - [x] stopped by P6 (docs/test-lists/BUG3a.md): without a fix, UI Automation's focused element is already the
        named bar button; what Narrator says "Menu" for is not known yet (Q381)
  - [x] version 2 (DEC Q382 b): popups named and F10 leads into the first menu, green on Windows; the arrow keys into
        the next menu and a sub menu (tests 10, 12): Q383 a; a disabled first entry (test 7): Q384 a; all green on CI
  - [x] every opened menu of a menu bar (both programs, all three windows with a bar) names its popup's item list
        with the menu's text; a JavaFX test
  - [x] a test on the Windows CI runner (DEC Q381 a): the UI Automation focus events, recorded over PowerShell, land
        inside a Menu named by its menu after F10, the arrow key right and into a sub menu (MenuNamesWindowsIT)
  - [x] README / docs/accessibility-guide.md if they say what F10 reads; the owner's check by hand is part of the big
        Windows check (CS7), no Windows start just for BUG3
- [x] **BUG4 The Legacy C# Support check is not run again after a new folder** (owner 2026-12-29) Depends: CS6 |
      Read: docs/test-lists/CS7.md (F2), docs/analysis/17 | Gate: test list
  - [x] the check runs again when the folder changes (the owner's choice): chosen at once, typed when the field is
        left (docs/test-lists/BUG4.md, tests 1-9)
  - [x] Enter in the folder field saves the dialog, as Enter does everywhere (DEC Q385 a)
- [x] **BUG5a Every window fits the screen** (owner 2026-12-29, at any scaling, DEC "Answers after CS7"; split from BUG5,
      docs/test-lists/BUG5.md P0) Depends: — | Read: docs/test-lists/BUG5.md, docs/analysis/16-accessibility.md |
      Gate: test list (BUG5.md, accepted 2026-12-30)
  - [x] seen by the owner: the settings window is taller than the screen at 100 % too (its save button out of
        reach); at 200 % the keyboard shortcuts window and the "new features" window (title bar out of reach); the
        main window's list does not shrink
  - [x] no window of either program opens taller or wider than the screen's usable area (FitToScreen, P1); the main
        window's lists shrink to 2 entries (queue, watched paths) and 5 rows before the window scrolls (P2, DEC
        Q388 a); tests 1-8
- [x] **BUG5b The new settings layout** (DEC Q377; split from BUG5) Depends: BUG5a | Read: docs/test-lists/BUG5.md,
      docs/analysis/16-accessibility.md | Gate: test list (BUG5.md, accepted 2026-12-30)
  - [x] the settings window of both programs: the group headings as a list on the left, the chosen group on the
        right (the owner's example https://i.sstatic.net/Dh4n8.png); keyboard and screen reader as in phase AC
        (SettingsPages, P4-P9); tests 9-19
## Phase CS: C# script compatibility on Windows (owner request 2026-12-28, DEC X12; order: owner 2026-12-28)

"Legacy C# Support": a template can run its scripts as C# through Roslyn, using the user's own installation of the
original C# stfu, as the old app did, instead of the Kotlin scripting. A courtesy for power users, built so that it
can easily be removed later (DEC "The legacy C# mode", "Answers to the CS1 questions"). It comes after phase AC and
before phase TI; CS1 refines it.

- [x] **CS1 Requirements** Depends: AC5 (started before AC5 at the owner's request, 2026-12-28) | Read: DEC X12, docs/analysis/00-legacy-findings.md (scripting) | Gate: stop
  - [x] docs/analysis/17-csharp-compatibility.md: how the old app ran C# scripts (Roslyn, its script API and
        globals, read in legacy-csharp/), what "the requirements are met" means (the old app's version and files, a
        .NET runtime, Windows only), how stfu-ok would call it (for example a small .NET host started as a process
        from the user's installation, talking over standard input and output, never in the JVM), the mapping of
        stfu-ok's script functions and template data to the old API, what happens when the requirements are not
        met (the template falls back to Kotlin, or stops with a clear error), security (the user's own
        installation only; no download, no copying of the old app's code into stfu-ok), and what of the fixed
        decision "Scripts: Kotlin scripting host API" changes
  - [x] the open questions to the owner (docs/QUESTIONS.md Q356-Q364), the steps after CS1 added to this phase
- The steps below are proposals of CS1 (analysis/17 section 5); Q356-Q367 are answered (DEC "Answers to the CS1
  questions").
- [x] **CS2 Spike: Roslyn from an old installation** Depends: CS1, Q356-Q367 | Read: docs/analysis/17 | Gate: stop
  - [x] throw-away, never committed: a host loads Roslyn 1.3.2 from a folder laid out like an old installation and
        runs a preparation script, a block and a cleanup script on the Windows CI runner; the findings go to
        analysis/17
- [x] **CS3 Core and settings** Depends: CS2 | Read: docs/analysis/17 | Gate: test list
  - [x] the template's Legacy C# Support flag, the setting for the folder, the requirements check (P3); a template
        whose requirements are missing stays usable, every `<<< >>>` gives "" (P5)
- [x] **CS4 The .NET host** Depends: CS2, Q369 | Read: docs/analysis/17 | Gate: test list
  - [x] the host program and its tests in CI (P2), the protocol over standard input and output
- [x] **CS5 The C# adapter** Depends: CS3, CS4 | Read: docs/analysis/17 | Gate: test list
  - [x] a second ScriptPort that starts one host per video and talks to it, timeouts, the ScriptPort contract
        tests for both adapters
- [x] **CS6 UI** Depends: CS5 | Read: docs/analysis/17, docs/analysis/16-accessibility.md | Gate: test list
  - [x] the checkbox in the template's expert mode with the red message, the folder in the settings group "Legacy
        C# Support", the C# standard functions (for example on a tab of their own); the host in the Windows
        package (a note for G1)
- [x] **CS7a1 The stfu-ok mock JAR** (DEC Q376, "Answers after CS7", "Answers during CS7a": Q389 a, Q391) Depends:
      CS6 | Read: docs/test-lists/CS7.md, DEC "Answers during CS7a" | Gate: test list
  - [x] module `stfu-ok-mock`: stfu-app with the Google adapter's beans replaced by fakes (a signed-in test channel,
        a timed upload, playlists, categories, mails to the log, its own database, "(Mock)" in the titles);
        `stfu-ok-mock.jar` from `mvn package`; never part of a release (architecture test); README: which JAR is which
- [x] **CS7a2 The Windows test JARs from the build** (DEC Q390 a) Depends: CS7a1 | Read: DEC "Answers during CS7a" |
      Gate: test list
  - [x] `scripts/windows-test-jars.sh` (profile windows-test, docs/test-lists/CS7a2.md P1 a) on Linux builds `stfu-ok-windows-test.jar`, `stfu-ok-mock-windows-test.jar` and
        the control program's, with JavaFX for Windows; README
- [x] **CS7a3 The playlist service mock JAR** (DEC Q392 a) Depends: CS7a1 | Read: DEC "Answers during CS7a",
      docs/analysis/15-playlistservice-old.md (only what the mock needs) | Gate: test list
  - [x] `stfu-ok-playlistservice-mock.jar`: the service with its Google part replaced by fakes (a test channel, its
        playlists, a task runs at once); never part of a release; README
- [x] **CS7b Make sure the big Windows check works** (DEC Q378) Depends: CS7a1-CS7a3 | Read: docs/test-lists/CS7.md,
      docs/test-lists/AC5.md, DEC "Answers after CS7" | Gate: test list (docs/test-lists/CS7b.md, accepted 2026-12-30)
  - [x] one checklist in docs/test-lists/CS7b.md: the rest of CS7 (A3-A7, B5, the rest of B4), the whole AC5.md
        list, and the checks by hand of every bug fixed by then
  - [x] every item is run before the owner gets the list: automated on the Windows CI runner with the mock JAR where
        that is possible, the rest traced in the code from a fresh start of the mock JAR without any sign-in; an item
        that is not shown to work is fixed first (with a test) or left out with its reason; how the run is automated
        as questions to the owner first
  - [x] the questions first (2026-12-30): Q393 c (a Windows smoke pass per window, details as JavaFX tests), Q394 a
        ("by hand" items with what CI checked), Q395 a (the three mock and Windows test JARs)
  - [x] 2026-12-30: tests 1-7 green (5-7 on the Windows CI runner); test 5 found five windows whose focused control
        had no name (no list or table was named), fixed in CS7b (Q396 a); the notes' text left out (Q397)
- [!] **CS7 The big Windows check by hand** (DEC Q378) Depends: CS7b, AC7 | Read: docs/analysis/17,
      docs/test-lists/CS7b.md | Gate: stop
  - [ ] the owner runs the list of CS7b in one Windows session with the mock JAR (fresh Windows test JARs), a C#
        template with their own old installation included; the findings fixed with tests
  - [ ] README and the user guide; the texts of AC6 (README, docs/accessibility-guide.md) updated with what the
        check finds (from AC5b)
  - [!] first run 2026-12-29 (docs/test-lists/CS7.md): the settings part held; the templates window needs a signed-in
        channel, which does not exist before phase YT, so A3-A7 could not be run; the rest runs with the JAR of CS7a
        (DEC Q376); findings BUG3-BUG5

## Phase RN: The name stfu-ok everywhere (owner 2026-12-29)

The project is stfu-ok; plain "stfu" is the old C# app, which is not developed. The modules and several names of the
new app still say "stfu" (a mistake from the build split, 2026-12-08). Before the first release they become stfu-ok,
so no user's settings or files need a migration. Placed after phase CS and before phase TI; when it comes is the
owner's call.

- [x] **RN1 What gets renamed** Depends: — | Read: README (the module table, the settings and the start sections),
      the poms, .github/workflows/, DEC Q298 | Gate: stop (done 2026-12-31: docs/analysis/19-naming.md, Q398-Q402)
  - [x] docs/analysis/19-naming.md: every name of the new app that says "stfu" but not "stfu-ok", where it is, and
        the new name: the module folders and artifactIds (25 `stfu-*` modules), the JAR names, the config keys
        (`stfu.*`), the environment variables (`STFU_*`), the files and folders (`stfu.db`, `stfu.css`, the app data
        and log folders), resource and bundle paths, D-Bus, tray, lock and instance names, the texts
  - [x] what must keep "stfu": every name of the old app (legacy-csharp/, the old installation's files that Legacy
        C# Support and phases TI and MG read)
  - [x] the open points as questions to the owner (for example: the `stfu.` key prefix as `stfu-ok.` or
        `stfuok.`, `STFU_OK_*`, the owner's own test data from earlier runs)
- [x] **RN2 Rename the modules** Depends: RN1 | Read: docs/analysis/19-naming.md | Gate: stop
  - [x] a refactoring without behaviour change: folders, artifactIds, module lists, CI workflows, architecture tests,
        README; all tests green, CI green on every job
- [x] **BUG6 Does a focus change reach UI Automation on Windows?** (DEC Q403 a, owner 2027-01-01; before RN3)
      Depends: RN2 | Read: docs/test-lists/AC7.md (test 27), QUESTIONS Q403 | Gate: test list
  - [x] seen on the Windows CI runner (Q403): after Shift+Tab in "Neue Funktionen" JavaFX's focus is on "Im Browser
        öffnen", UI Automation still reports "Schließen"; the window never counts as focused in JavaFX
  - [x] the cause, found with diagnostic output of the smoke test on the Windows runner (run 53162122571): a second
        "Neue Funktionen" window (Q404); focus changes do reach UI Automation; a nameless check box (Q405)
  - [x] docs/test-lists/BUG6.md: the fix and its tests; test 27 and the Tab check green on the runner (run
        53186083220; the notes area a read-only text area, Q406 a) (DEC "Answers to the BUG6
        questions": every window from the main window is modal over it, "Playlistservice" apart; the tick's check box
        named by its row)
- [x] **RN3 Rename the names users see** Depends: RN2 | Read: docs/analysis/19-naming.md, DEC "Answers to the RN1
      questions" | Gate: test list
  - [x] config keys, environment variables, files and folders, texts, as RN1 decided; tests first where a name is
        behaviour (for example the database file's default name); README (docs/test-lists/RN3.md)
- [x] **BUG7 Tests never use the real data folder** (owner 2027-01-02, after RN3) Depends: RN3 | Read:
      docs/test-lists/BUG7.md
  - [x] a test run whose config missed a key (RN3, 2027-01-01 20:45) fell back to the real
        `~/.local/share/stfu-ok` and wrote a database and log lines there; Maven's test runs point the application
        data directory into `target/`, checked by a unit test and an integration test
- [!] **BUG8 The arrow key right after our F10 is flaky on Windows** (owner 2027-01-02) Depends: BUG3a | Read:
      docs/test-lists/BUG3a.md | Gate: test list (accepted 2027-01-02, P1-P3)
  - [x] seen on the Windows CI runner: `MenuNamesWindowsIT` test 10 red in the first attempt of runs 52952991479 and
        53287605221, green on rerun; UI Automation got only F10's `'Settings...' in 'File'`, then no focus event for
        2.5 s (a green run gets `'YouTube account' in 'Channel'` right after the key); runs 52789779164 and
        52871852177 were the smoke test before BUG6, not this test
  - [x] the cause, found with JavaFX's side of the test logged beside UI Automation's on a throw-away branch
        (spike/BUG8-lead-in-timing, never merged): the robot's first key goes to the terminal still in front
        (Windows' foreground window), not the app (docs/test-lists/BUG8.md)
  - [ ] docs/test-lists/BUG8.md: the fix and its tests; test 10 green in several Windows runs in a row (stopped by
        Q407: P2 as a step of its own does not lose the key, CI run 53317205897)

## Phase TI: Import of the old templates (owner 2026-12-28, DEC "Answers to the CS1 questions", Q360)

The old app's JSON templates come into stfu-ok, so that existing users keep their templates. It comes after phase CS
(an imported template with C# scripts can then get Legacy C# Support) and before phase MG; TI1 refines it.

- [ ] **TI1 Requirements** Depends: phase CS | Read: DEC Q15, Q82, docs/analysis/10-import-and-move-proposals.md
      (the import of the old JSON files), legacy-csharp/ (the files below `settings`) | Gate: stop
  - [ ] docs/analysis/18-template-import.md: the proposals of D3 checked against the old source (fields, versions of
        the JSON, planned videos, scripts), what happens with C# scripts (DEC Q15 "needs conversion", or Legacy C#
        Support), which account the data gets (D3 proposes the first old account's channel; several old accounts),
        which of the old files are in scope (the owner decides), and the steps after TI1
  - [ ] the open questions to the owner, the steps after TI1 added to this phase

## Phase MG: Migration assistant (owner request 2026-12-28, DEC X14)

On start, when the database is empty, a dialog offers the import of the old stfu (phase TI): the user chooses the
old folder, confirms, the import runs, then the user is asked to sign in to YouTube again (a new sign-in: stfu-ok has
its own OAuth client, and tokens are never imported, D3). Every "no" or "cancel" leads to the app. It comes after
phase TI and before phase YT; MG1 refines it.

- [ ] **MG1 Requirements** Depends: phase TI | Read: DEC X14, docs/analysis/18-template-import.md | Gate: stop
  - [ ] docs/analysis/20-migration-assistant.md: what "the database is empty" means (D3: no templates, directories,
        queue or archive; an account alone?), the dialog's pages (question, folder, what was found, confirmation,
        result, sign-in), what happens when the user signs in with another channel than the imported one (A1: the
        imported data stays with its account), whether the assistant can also be started from a menu, whether the
        folder also becomes the Legacy C# Support folder (the old data is in `settings` next to the old program),
        keyboard and screen reader use (phase AC), the steps after MG1
  - [ ] the open questions to the owner, the steps after MG1 added to this phase

## Phase YT: Official YouTube client (owner request 2026-12-19, DEC X7; order: owner 2026-12-28)

So that the app is a verified Google OAuth client without the "unverified app" warning and may upload publicly.
YT4 (the submission) comes after phase G, so that the demo video and the audit show the released build.

- [ ] **YT1 Requirements** Depends: phase MG | Read: DEC X7, Q264-Q266, Q279-Q280 | Gate: stop
  - [ ] docs/analysis/13-google-verification.md: current Google and YouTube requirements, each with its source:
        OAuth consent screen and brand verification, the scopes (youtube is sensitive; gmail.send is restricted and
        needs a yearly third-party security assessment), the YouTube API Services audit (uploads of unaudited
        projects stay private), quota, the user cap of unverified apps; a checklist of what the owner must do
- [ ] **YT2 Website** Depends: YT1 | Read: DEC Q265 | Gate: test list
  - [ ] GitHub Pages site: home page with the app's purpose, privacy policy, terms of use, data deletion, contact;
        the domain verified for the consent screen
- [ ] **YT3 App changes for the policies** Depends: YT1 | Read: docs/analysis/13 | Gate: test list
  - [ ] what YT1 shows the app must do: links to the privacy policy and YouTube's terms, revoking access and
        deleting stored Google data, the scopes reduced to what is needed, the client id shipped by the build
- [ ] **YT5 Mail notifications over SMTP** (DEC Q264 b) Depends: — | Read: DEC X8, "Answers after CS7" | Gate:
      test list
  - [ ] mail notifications go over SMTP with the user's own mail server instead of gmail.send; the gmail.send scope
        is dropped; the open points as questions to the owner first (the settings, the encryption, where the password
        is kept, what replaces the mail sign-in in the main window); README
- AC5b (the screen reader check with a signed-in channel) is no longer here: it is part of the big Windows check CS7
  with the mock JAR (DEC Q378)

## Phase G: Packaging and wrap-up

- [ ] **G1 Windows build** Depends: B4, F1 | Read: spec/13-packaging.md
  - [ ] jlink and jpackage config, .exe with embedded runtime, module checks documented
  - note from CS6 (DEC Q372 a): Legacy C# Support puts nothing into the package. The JAR of
    stfu-ok-adapter-legacy-csharp carries the host's C# source; the app compiles it on the user's machine with the
    csc.exe of .NET Framework into <app data>/legacy-csharp/. The package needs no .NET; an antivirus may look at the
    new exe the first time. Check that the resource survives jlink/jpackage.
- [ ] **G2 Linux build** Depends: G1 | Read: spec/13-packaging.md, spec/08-taskbar.md
  - [ ] .desktop file matching the taskbar adapter, installable package if feasible
  - [ ] the control program's start entry ("STFU-OK Playlistservice", stfu-ok-playlistservice-control.jar) in the
        packages of G1-G3 (DEC Q293, Q330 a)
- [ ] **G3 macOS build** Depends: G1 | Read: spec/13-packaging.md
  - [ ] .app with embedded runtime
- [ ] **G4 Run scripts** Depends: B2 | Read: spec/13-packaging.md
  - [ ] run.bat and run.sh with Java check, forwarding all arguments
- [ ] **G5 Packaged-build verification and CI packaging**
  Depends: G1-G4, E8, E11, E12, E13 | Read: spec/13-packaging.md
  - [ ] CI matrix builds per OS, verification checklist for packaged builds (script runtime with extra JARs, notifications, power actions, taskbar, Updater: check, download, install, release notes)
- [ ] **G6 Two JARs** (owner request 2026-12-19, DEC X7) Depends: G5 | Read: DEC X7
  - [ ] the app JAR built twice: stfu-ok.jar (without version, for debugging) and stfu-ok-<version>.jar (for the
        GitHub release and wherever a versioned file is needed)
  - [ ] stfu-ok-playlistservice.jar and stfu-ok-playlistservice-control.jar (PS10, target/release/) as release
        assets with the same version as stfu-ok (DEC Q295, Q330 a)
- [ ] **E13b Updater in the packaged builds** (DEC Q122)
  Depends: E13a, G3 | Read: ADD section 10, spec/13-packaging.md
  - [ ] the whole update (check, download, verification, install, restart, release notes) verified in the packaged builds on Windows, macOS and Linux, fixes for what that shows
  - [ ] the control program uses the Automatic Update as stfu-ok does; the playlist service only reports its
        version, and stfu-ok and the control program show when a newer one exists (DEC Q294, Q331 a)

## Phase YT, submission (after phase G, owner 2026-12-28)

- [ ] **YT4 Client and submission** Depends: YT2, YT3, G6 | Read: docs/analysis/13 | Gate: stop
  - [ ] step-by-step guide for the owner: Google Cloud project, OAuth client id and secret, consent screen,
        verification and audit forms, demo video; the client id reaches the release build through a CI secret

## Phase LR: Linux package repositories (owner request 2026-12-19, DEC X7)

- [ ] **LR1 Repository hosting** Depends: G2, G5 | Read: DEC X7, Q267-Q268 | Gate: stop
  - [ ] docs/analysis/14-linux-repositories.md: .deb (apt) and .rpm (zypper, dnf) repositories, signing key,
        hosting on GitHub Pages or the owner's server or the openSUSE Build Service, with a setup guide
- [ ] **LR2 Publishing** Depends: LR1 | Read: docs/analysis/14 | Gate: test list
  - [ ] CI publishes each release into the repositories; install instructions for users
- [ ] **LR3 Updater for package installs** Depends: LR1, E13b | Read: DEC Q269 | Gate: test list
  - [ ] the app knows whether the package manager installed it; then the update offer shows no download link
        and installs nothing itself, it points to the package manager

## Phase H: Documentation

- [ ] **H1 Documentation wrap-up** Depends: all | Read: spec/12 (contributor guide), spec/09 (rule 13)
  - [ ] README, how to add a language, how to add web, API or CLI adapters later
  - [ ] AI/LLM-friendly user documentation (owner request 2026-12-18): one self-contained, linkable file (for
        example docs/USER-GUIDE-FOR-AI.md, mirrored in the GitHub wiki) that describes every setting, window,
        template feature, script function and their effects precisely, with goal-oriented recipes, so that a user can
        give an AI the link plus how they want to use the uploader and get exact setup instructions
- [ ] **H2 Documentation comments** (owner request 2026-12-19, DEC X7) Depends: all | Read: DEC Q270
  - [ ] a KDoc comment on every public class, function and property of every module, kept complete by a check
